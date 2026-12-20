package com.homes.admin.dto;

import com.homes.admin.model.PropertyModerationAction;
import lombok.Builder;
import lombok.Getter;

import java.time.OffsetDateTime;
import java.util.UUID;

@Getter
@Builder
public class PropertyModerationAuditResponse {

    private UUID id;
    private UUID propertyId;
    private UUID adminId;
    private PropertyModerationAction action;
    private String reason;
    private OffsetDateTime createdAt;
}