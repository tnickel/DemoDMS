package com.demodms.dto;

import com.demodms.model.AclObjectType;
import com.demodms.model.AclPermission;
import com.demodms.model.AclPrincipalType;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record AclRequest(
    @NotNull UUID principalId,
    @NotNull AclPrincipalType principalType,
    @NotNull AclPermission permission,
    boolean granted
) {}
