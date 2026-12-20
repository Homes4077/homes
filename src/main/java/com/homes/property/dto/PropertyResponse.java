
package com.homes.property.dto;

import com.homes.property.model.ListingType;
import com.homes.property.model.PropertyStatus;
import com.homes.property.model.PropertyType;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Getter
@Builder
public class PropertyResponse {

    private UUID id;

    private String title;
    private String description;

    private ListingType listingType;
    private PropertyType propertyType;

    private BigDecimal price;
    private String currency;

    private Integer bedrooms;
    private BigDecimal bathrooms;

    private String county;
    private String town;
    private String neighbourhood;
    private String streetAddress;

    private BigDecimal latitude;
    private BigDecimal longitude;

    private PropertyStatus status;

    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
}
