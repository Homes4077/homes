package com.homes.property.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
public class PropertyMedia {

    private UUID id;
    private UUID propertyId;
    private MediaType mediaType;
    private String storageKey;
    private String mediaUrl;
    private String originalFilename;
    private String contentType;
    private Long fileSize;
    private boolean cover;
    private int displayOrder;
    private OffsetDateTime createdAt;
    private MediaDeletionStatus deletionStatus;
    private OffsetDateTime deletionRequestedAt;
    private int deletionAttempts;
    private String lastDeletionError;
}