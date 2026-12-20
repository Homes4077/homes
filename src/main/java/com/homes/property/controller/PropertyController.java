
package com.homes.property.controller;

import com.homes.property.dto.CreatePropertyRequest;
import com.homes.property.dto.PropertyResponse;
import com.homes.property.model.PropertyStatus;
import com.homes.property.dto.PropertySearchRequest;
import com.homes.property.dto.PropertySearchResponse;
import org.springframework.web.bind.annotation.ModelAttribute;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import java.util.UUID;
import com.homes.property.service.PropertyService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.GetMapping;
import java.util.List;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestParam;


@RestController
@RequestMapping("/api/v1/properties")
@RequiredArgsConstructor
public class PropertyController {

    private final PropertyService propertyService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PropertyResponse createProperty(
            @Valid @RequestBody CreatePropertyRequest request,
            Authentication authentication
    ) {
        UUID userId = UUID.fromString(authentication.getName());

        return propertyService.createProperty(userId, request);
    }
    @GetMapping
    public PropertySearchResponse searchPublishedProperties(
            @Valid @ModelAttribute PropertySearchRequest request
    ) {
        return propertyService.searchPublishedProperties(request);
    }
    @GetMapping("/{propertyId}")
    public PropertyResponse getPropertyById(
            @PathVariable UUID propertyId
    ) {
        return propertyService.getPropertyById(propertyId);
    }
    @GetMapping("/my-listings")
    public List<PropertyResponse> getMyProperties(
            Authentication authentication
    ) {
        UUID userId = UUID.fromString(authentication.getName());

        return propertyService.getMyProperties(userId);
    }
    @GetMapping("/my-listings/{propertyId}")
    public PropertyResponse getMyPropertyById(
            @PathVariable UUID propertyId,
            Authentication authentication
    ) {
        UUID userId = UUID.fromString(authentication.getName());


        return propertyService.getMyPropertyById(userId, propertyId);
    }
    @PutMapping("/{propertyId}")
    public PropertyResponse updateProperty(
            @PathVariable UUID propertyId,
            @Valid @RequestBody CreatePropertyRequest request,
            Authentication authentication
    ) {
        UUID userId = UUID.fromString(authentication.getName());

        return propertyService.updateProperty(userId, propertyId, request);
    }
    @DeleteMapping("/{propertyId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void archiveProperty(
            @PathVariable UUID propertyId,
            Authentication authentication
    ){
        UUID userId = UUID.fromString(authentication.getName());

        propertyService.archiveProperty(userId, propertyId);
    }
    @PostMapping("/{propertyId}/publish")
    public PropertyResponse publishProperty(
            @PathVariable UUID propertyId,
            Authentication authentication
    ) {
        UUID userId = UUID.fromString(authentication.getName());

        return propertyService.publishProperty(userId, propertyId);
    }

    @PostMapping("/{propertyId}/restore")
    public PropertyResponse restoreArchivedProperty(
            @PathVariable UUID propertyId,
            Authentication authentication
    ) {
        UUID userId = UUID.fromString(authentication.getName());

        return propertyService.restoreArchivedProperty(
                userId,
                propertyId
        );
    }

    @PatchMapping("/{propertyId}/complete")
    public PropertyResponse markPropertyAsCompleted(
            @PathVariable UUID propertyId,
            @RequestParam PropertyStatus status,
            Authentication authentication
    ){
        UUID userId=UUID.fromString(authentication.getName());
        return propertyService.markPropertyAsCompleted(
                userId,
                propertyId,
                status
        );
    }

}
