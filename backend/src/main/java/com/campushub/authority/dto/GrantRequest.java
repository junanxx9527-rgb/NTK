package com.campushub.authority.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/** 分封请求。 */
public record GrantRequest(
        @NotNull Long granteeId,
        @NotNull Short level,
        @NotNull Long scopeOrgId,
        @NotEmpty List<String> scopeCategories
) {}
