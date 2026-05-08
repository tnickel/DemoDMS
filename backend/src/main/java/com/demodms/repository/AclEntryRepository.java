package com.demodms.repository;

import com.demodms.model.AclEntry;
import com.demodms.model.AclObjectType;
import com.demodms.model.AclPermission;
import com.demodms.model.AclPrincipalType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface AclEntryRepository extends JpaRepository<AclEntry, UUID> {

    List<AclEntry> findByObjectIdAndObjectType(UUID objectId, AclObjectType objectType);

    @Query("""
        SELECT a FROM AclEntry a
        WHERE a.objectId = :objectId
          AND a.objectType = :objectType
          AND a.principalId IN :principalIds
          AND a.permission = :permission
    """)
    List<AclEntry> findByObjectAndPrincipalsAndPermission(
        @Param("objectId") UUID objectId,
        @Param("objectType") AclObjectType objectType,
        @Param("principalIds") List<UUID> principalIds,
        @Param("permission") AclPermission permission
    );

    void deleteByObjectIdAndObjectType(UUID objectId, AclObjectType objectType);

    @Query("""
        SELECT DISTINCT a.objectId FROM AclEntry a
        WHERE a.objectType = :objectType
          AND a.principalId IN :principalIds
          AND a.permission = :permission
          AND a.granted = true
    """)
    List<UUID> findAccessibleObjectIds(
        @Param("objectType") AclObjectType objectType,
        @Param("principalIds") List<UUID> principalIds,
        @Param("permission") AclPermission permission
    );
}
