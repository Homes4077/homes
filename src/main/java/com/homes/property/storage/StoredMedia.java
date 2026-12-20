
package com.homes.property.storage;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class StoredMedia {

    private String storageKey;
    private String secureUrl;
    private String resourceType;
    private String format;
    private Long fileSize;
}
