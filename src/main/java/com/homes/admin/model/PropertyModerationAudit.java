package com.homes.admin.model;

import lombok.Builder;
import lombok.Getter;

import java.time.OffsetDateTime;
import java.util.UUID;

@Getter
@Builder
public class PropertyModerationAudit {

    private UUID id;
    private UUID propertyId;
    private UUID adminId;
    private PropertyModerationAction action;
    private String reason;
    private OffsetDateTime createdAt;
}