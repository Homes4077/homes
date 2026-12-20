
package com.homes.property.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
public class Property {

    private UUID id;
    private UUID createdBy;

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
