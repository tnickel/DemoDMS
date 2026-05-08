package com.demodms.model;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

/**
 * ACL-Eintrag: Definiert eine Berechtigung für einen Principal (User/Gruppe)
 * auf einem Objekt (Dokument/Ordner).
 *
 * granted = true  → Berechtigung erteilt
 * granted = false → Berechtigung explizit entzogen (überschreibt Vererbung)
 */
@Entity
@Table(name = "acl_entries", indexes = {
    @Index(name = "idx_acl_object", columnList = "object_id, object_type"),
    @Index(name = "idx_acl_principal", columnList = "principal_id, principal_type")
})
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class AclEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "object_id", nullable = false)
    private UUID objectId;

    @Enumerated(EnumType.STRING)
    @Column(name = "object_type", nullable = false, length = 20)
    private AclObjectType objectType;

    @Column(name = "principal_id", nullable = false)
    private UUID principalId;

    @Enumerated(EnumType.STRING)
    @Column(name = "principal_type", nullable = false, length = 20)
    private AclPrincipalType principalType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AclPermission permission;

    @Column(nullable = false)
    @Builder.Default
    private Boolean granted = true;
}
