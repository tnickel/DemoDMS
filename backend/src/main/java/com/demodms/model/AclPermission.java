package com.demodms.model;

/**
 * Berechtigungsstufen im ACL-System.
 * READ: Dokument/Ordner lesen
 * WRITE: Dokument/Ordner bearbeiten
 * DELETE: Dokument/Ordner löschen
 * ADMIN: Berechtigungen verwalten
 */
public enum AclPermission {
    READ,
    WRITE,
    DELETE,
    ADMIN
}
