
package com.homes.property.dto;

import com.homes.property.model.ListingType;
import com.homes.property.model.PropertyType;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.DecimalMax;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
public class CreatePropertyRequest {

    @NotBlank(message = "Property title is required")
    @Size(max = 200)
    private String title;

    @Size(max = 5000, message = "Description cannot exceed 5000 characters")
    private String description;

    @NotNull(message = "Listing type is required")
    private ListingType listingType;

    @NotNull(message = "Property type is required")
    private PropertyType propertyType;

    @NotNull(message = "Property price is required")
    @DecimalMin(value = "0.00", inclusive = false)
    @Digits(integer = 12, fraction = 2)
    private BigDecimal price;

    @Min(value = 0, message = "Bedrooms cannot be negative")
    @Max(value = 100, message = "Bedrooms cannot exceed 100")
    private Integer bedrooms;

    @DecimalMin(value = "0.0", message = "Bathrooms cannot be negative")
    @DecimalMax(value = "100.0", message = "Bathrooms cannot exceed 100")
    @Digits(integer = 3, fraction = 1)
    private BigDecimal bathrooms;

    @NotBlank(message = "County is required")
    @Size(max = 100)
    private String county;

    @NotBlank(message = "Town is required")
    @Size(max = 100)
    private String town;

    @Size(max = 150)
    private String neighbourhood;

    @Size(max = 255)
    private String streetAddress;

    @DecimalMin(value = "-90.0", message = "Latitude cannot be below -90")
    @DecimalMax(value = "90.0", message = "Latitude cannot exceed 90")
    @Digits(integer = 3, fraction = 7)
    private BigDecimal latitude;

    @DecimalMin(value = "-180.0", message = "Longitude cannot be below -180")
    @DecimalMax(value = "180.0", message = "Longitude cannot exceed 180")
    @Digits(integer = 3, fraction = 7)
    private BigDecimal longitude;


    @AssertTrue(message = "Latitude and longitude must be provided together")
    public boolean isCoordinatePairValid() {
        return (latitude == null && longitude == null)
                || (latitude != null && longitude != null);
    }

}
