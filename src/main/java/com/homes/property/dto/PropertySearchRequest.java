package com.homes.property.dto;

import com.homes.property.model.ListingType;
import com.homes.property.model.PropertyType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class PropertySearchRequest {

    @Size(max = 100)
    private String county;

    @Size(max = 100)
    private String town;

    @Size(max = 150)
    private String neighbourhood;

    @Size(max = 150)
    private String location;

    private ListingType listingType;

    private PropertyType propertyType;

    @DecimalMin(value = "0.00", inclusive = false)
    private BigDecimal minPrice;

    @DecimalMin(value = "0.00", inclusive = false)
    private BigDecimal maxPrice;

    @Min(0)
    @Max(100)
    private Integer bedrooms;

    @Min(0)
    private int page = 0;

    @Min(1)
    @Max(50)
    private int size = 10;

    private String sortBy = "createdAt";

    private String sortDirection = "DESC";
}