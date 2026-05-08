package com.demodms.webdav;

import com.demodms.model.*;
import com.demodms.repository.UserRepository;
import com.demodms.service.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * WebDAV-Controller – Implementiert WebDAV-Operationen als zentraler Request-Handler.
 * Authentifizierung über HTTP Basic Auth (mappt auf DemoDMS-User).
 * Alle Operationen sind ACL-geprüft.
 *
 * Unterstützte Methoden: PROPFIND, GET, PUT, DELETE, MKCOL, OPTIONS
 */
@Controller
@RequiredArgsConstructor
@Slf4j
public class WebDavController {

    private final FolderService folderService;
    private final DocumentService documentService;
    private final AclService aclService;
    private final StorageService storageService;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    /**
     * Zentraler Request-Handler für alle WebDAV-Methoden.
     */
    @RequestMapping(value = "/webdav/**")
    public ResponseEntity<?> handleWebDav(HttpServletRequest request) throws IOException {
        String method = request.getMethod().toUpperCase();

        return switch (method) {
            case "OPTIONS" -> handleOptions();
            case "PROPFIND" -> handlePropfind(request);
            case "GET" -> handleGet(request);
            case "PUT" -> handlePut(request);
            case "MKCOL" -> handleMkcol(request);
            case "DELETE" -> handleDelete(request);
            default -> ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED).build();
        };
    }

    private ResponseEntity<Void> handleOptions() {
        return ResponseEntity.ok()
            .header("DAV", "1, 2")
            .header("Allow", "OPTIONS, GET, PUT, DELETE, PROPFIND, MKCOL")
            .header("MS-Author-Via", "DAV")
            .build();
    }

    private ResponseEntity<String> handlePropfind(HttpServletRequest request) {
        UUID userId = authenticateBasic(request);
        if (userId == null) return unauthorizedResponse();

        String path = extractPath(request);
        log.debug("WebDAV PROPFIND: {}", path);

        StringBuilder xml = new StringBuilder();
        xml.append("<?xml version=\"1.0\" encoding=\"utf-8\"?>\n");
        xml.append("<D:multistatus xmlns:D=\"DAV:\">\n");

        if (path.isEmpty() || path.equals("/")) {
            xml.append(buildCollectionResponse("/webdav/", "DemoDMS"));
            List<Folder> folders = folderService.getRootFolders();
            for (Folder f : folders) {
                if (aclService.hasPermission(userId, f.getId(), AclObjectType.FOLDER, AclPermission.READ)) {
                    xml.append(buildCollectionResponse("/webdav/" + f.getName() + "/", f.getName()));
                }
            }
        } else {
            Folder folder = findFolderByPath(path, userId);
            if (folder != null) {
                xml.append(buildCollectionResponse("/webdav" + path + "/", folder.getName()));
                for (Folder child : folderService.getChildren(folder.getId())) {
                    if (aclService.hasPermission(userId, child.getId(), AclObjectType.FOLDER, AclPermission.READ)) {
                        xml.append(buildCollectionResponse("/webdav" + path + "/" + child.getName() + "/", child.getName()));
                    }
                }
                for (Document doc : documentService.getByFolder(folder.getId())) {
                    if (aclService.hasPermission(userId, doc.getId(), AclObjectType.DOCUMENT, AclPermission.READ)
                        || aclService.hasPermission(userId, folder.getId(), AclObjectType.FOLDER, AclPermission.READ)) {
                        xml.append(buildFileResponse("/webdav" + path + "/" + doc.getTitle(),
                            doc.getTitle(), doc.getMimeType(), doc.getSizeBytes(), doc.getCreatedAt().toString()));
                    }
                }
            } else {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body("");
            }
        }

        xml.append("</D:multistatus>");
        return ResponseEntity.status(207)
            .contentType(MediaType.APPLICATION_XML)
            .body(xml.toString());
    }

    private ResponseEntity<?> handleGet(HttpServletRequest request) throws IOException {
        UUID userId = authenticateBasic(request);
        if (userId == null) return unauthorizedResponse();

        String path = extractPath(request);
        log.debug("WebDAV GET: {}", path);

        Document doc = findDocumentByPath(path, userId);
        if (doc == null) return ResponseEntity.notFound().build();

        if (!aclService.hasPermission(userId, doc.getId(), AclObjectType.DOCUMENT, AclPermission.READ)
            && (doc.getFolder() == null || !aclService.hasPermission(userId, doc.getFolder().getId(), AclObjectType.FOLDER, AclPermission.READ))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        InputStream is = documentService.getFileContent(doc.getId());
        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(doc.getMimeType()))
            .contentLength(doc.getSizeBytes())
            .body(new InputStreamResource(is));
    }

    private ResponseEntity<Void> handlePut(HttpServletRequest request) throws IOException {
        UUID userId = authenticateBasic(request);
        if (userId == null) return unauthorizedResponse();

        String path = extractPath(request);
        log.debug("WebDAV PUT: {}", path);

        String parentPath = path.substring(0, path.lastIndexOf('/'));
        String filename = path.substring(path.lastIndexOf('/') + 1);

        Folder parentFolder = findFolderByPath(parentPath, userId);
        if (parentFolder == null) return ResponseEntity.status(HttpStatus.CONFLICT).build();

        if (!aclService.hasPermission(userId, parentFolder.getId(), AclObjectType.FOLDER, AclPermission.WRITE)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        byte[] content = request.getInputStream().readAllBytes();
        String checksum = storageService.calculateChecksum(content);
        String filePath = storageService.store(content, filename);

        log.info("WebDAV PUT: '{}' -> Ordner '{}' ({} Bytes, SHA256: {})",
            filename, parentFolder.getName(), content.length, checksum.substring(0, 8));

        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    private ResponseEntity<Void> handleMkcol(HttpServletRequest request) {
        UUID userId = authenticateBasic(request);
        if (userId == null) return unauthorizedResponse();

        String path = extractPath(request);
        log.debug("WebDAV MKCOL: {}", path);

        String parentPath = path.substring(0, path.lastIndexOf('/'));
        String folderName = path.substring(path.lastIndexOf('/') + 1);

        UUID parentId = null;
        if (!parentPath.isEmpty()) {
            Folder parent = findFolderByPath(parentPath, userId);
            if (parent == null) return ResponseEntity.status(HttpStatus.CONFLICT).build();
            if (!aclService.hasPermission(userId, parent.getId(), AclObjectType.FOLDER, AclPermission.WRITE))
                return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
            parentId = parent.getId();
        }

        folderService.create(folderName, parentId, userId);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    private ResponseEntity<Void> handleDelete(HttpServletRequest request) {
        UUID userId = authenticateBasic(request);
        if (userId == null) return unauthorizedResponse();

        String path = extractPath(request);
        log.debug("WebDAV DELETE: {}", path);

        Document doc = findDocumentByPath(path, userId);
        if (doc != null) {
            if (!aclService.hasPermission(userId, doc.getId(), AclObjectType.DOCUMENT, AclPermission.DELETE))
                return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
            documentService.delete(doc.getId(), userId);
            return ResponseEntity.noContent().build();
        }

        Folder folder = findFolderByPath(path, userId);
        if (folder != null) {
            if (!aclService.hasPermission(userId, folder.getId(), AclObjectType.FOLDER, AclPermission.DELETE))
                return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
            folderService.delete(folder.getId(), userId);
            return ResponseEntity.noContent().build();
        }

        return ResponseEntity.notFound().build();
    }

    // ── Hilfsmethoden ──

    private UUID authenticateBasic(HttpServletRequest request) {
        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Basic ")) return null;
        String decoded = new String(Base64.getDecoder().decode(authHeader.substring(6)), StandardCharsets.UTF_8);
        String[] parts = decoded.split(":", 2);
        if (parts.length != 2) return null;
        return userRepository.findByUsername(parts[0])
            .filter(u -> passwordEncoder.matches(parts[1], u.getPasswordHash()))
            .map(User::getId).orElse(null);
    }

    @SuppressWarnings("unchecked")
    private <T> ResponseEntity<T> unauthorizedResponse() {
        return (ResponseEntity<T>) ResponseEntity.status(HttpStatus.UNAUTHORIZED)
            .header("WWW-Authenticate", "Basic realm=\"DemoDMS WebDAV\"").build();
    }

    private Folder findFolderByPath(String path, UUID userId) {
        if (path == null || path.isEmpty() || path.equals("/")) return null;
        String[] parts = path.replaceAll("^/|/$", "").split("/");
        List<Folder> current = folderService.getRootFolders();
        Folder found = null;
        for (String part : parts) {
            found = null;
            for (Folder f : current) {
                if (f.getName().equals(part)) { found = f; break; }
            }
            if (found == null) return null;
            current = folderService.getChildren(found.getId());
        }
        return found;
    }

    private Document findDocumentByPath(String path, UUID userId) {
        if (path == null || path.isEmpty()) return null;
        String parentPath = path.substring(0, path.lastIndexOf('/'));
        String docTitle = path.substring(path.lastIndexOf('/') + 1);
        Folder folder = findFolderByPath(parentPath, userId);
        if (folder == null) return null;
        return documentService.getByFolder(folder.getId()).stream()
            .filter(d -> d.getTitle().equals(docTitle)).findFirst().orElse(null);
    }

    private String extractPath(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String path = uri.replaceFirst("^/webdav", "");
        return path.isEmpty() ? "/" : path;
    }

    private String buildCollectionResponse(String href, String displayName) {
        return "<D:response>\n  <D:href>" + escapeXml(href) + "</D:href>\n" +
            "  <D:propstat>\n    <D:prop>\n      <D:displayname>" + escapeXml(displayName) + "</D:displayname>\n" +
            "      <D:resourcetype><D:collection/></D:resourcetype>\n    </D:prop>\n" +
            "    <D:status>HTTP/1.1 200 OK</D:status>\n  </D:propstat>\n</D:response>\n";
    }

    private String buildFileResponse(String href, String displayName, String contentType,
                                      long contentLength, String lastModified) {
        return "<D:response>\n  <D:href>" + escapeXml(href) + "</D:href>\n" +
            "  <D:propstat>\n    <D:prop>\n      <D:displayname>" + escapeXml(displayName) + "</D:displayname>\n" +
            "      <D:resourcetype/>\n      <D:getcontenttype>" + contentType + "</D:getcontenttype>\n" +
            "      <D:getcontentlength>" + contentLength + "</D:getcontentlength>\n" +
            "      <D:getlastmodified>" + lastModified + "</D:getlastmodified>\n    </D:prop>\n" +
            "    <D:status>HTTP/1.1 200 OK</D:status>\n  </D:propstat>\n</D:response>\n";
    }

    private String escapeXml(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
            .replace("\"", "&quot;").replace("'", "&apos;");
    }
}
