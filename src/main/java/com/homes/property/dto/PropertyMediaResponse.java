package com.homes.property.dto;

import com.homes.property.model.MediaType;
import lombok.Builder;
import lombok.Getter;

import java.time.OffsetDateTime;
import java.util.UUID;

@Getter
@Builder
public class PropertyMediaResponse {

    private UUID id;
    private MediaType mediaType;
    private String mediaUrl;
    private String originalFilename;
    private String contentType;
    private Long fileSize;
    private boolean cover;
    private int displayOrder;
    private OffsetDateTime createdAt;
}