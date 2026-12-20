package com.homes.property.controller;

import com.homes.property.dto.PropertyMediaResponse;
import com.homes.property.service.PropertyMediaService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/properties/{propertyId}/media")
@RequiredArgsConstructor
public class PropertyMediaController {

    private final PropertyMediaService propertyMediaService;
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public PropertyMediaResponse uploadMedia(
            @PathVariable UUID propertyId,
            @RequestPart("file") MultipartFile file,
            Authentication authentication
    ) {

        UUID userId = UUID.fromString(authentication.getName());

        return propertyMediaService.uploadMedia(
                userId,
                propertyId,
                file
        );
    }

    @GetMapping
    public List<PropertyMediaResponse> getPropertyMedia(
            @PathVariable UUID propertyId
    ) {
        return propertyMediaService.getPublicMediaResponse(propertyId);
    }
    @GetMapping("/manage")
    public List<PropertyMediaResponse> getOwnedPropertyMedia(
            @PathVariable UUID propertyId,
            Authentication authentication
    ) {
        UUID userId = UUID.fromString(authentication.getName());

        return propertyMediaService.getOwnedMediaResponse(
                userId,
                propertyId
        );
    }
    @PatchMapping("/{mediaId}/cover")
    public void setCoverImage(
            @PathVariable UUID propertyId,
            @PathVariable UUID mediaId,
            Authentication authentication
    ) {
        UUID userId = UUID.fromString(authentication.getName());

        propertyMediaService.setCoverImage(
                userId,
                propertyId,
                mediaId
        );
    }
    @PatchMapping("/{mediaId}/order")
    public void updateDisplayOrder(
            @PathVariable UUID propertyId,
            @PathVariable UUID mediaId,
            @RequestParam int displayOrder,
            Authentication authentication
    ) {
        UUID userId = UUID.fromString(authentication.getName());

        propertyMediaService.updateDisplayOrder(
                userId,
                propertyId,
                mediaId,
                displayOrder
        );
    }
    @DeleteMapping("/{mediaId}")
    public void deleteMedia(
            @PathVariable UUID propertyId,
            @PathVariable UUID mediaId,
            Authentication authentication
    ) {
        UUID userId = UUID.fromString(authentication.getName());

        propertyMediaService.deleteMedia(
                userId,
                propertyId,
                mediaId
        );
    }
}