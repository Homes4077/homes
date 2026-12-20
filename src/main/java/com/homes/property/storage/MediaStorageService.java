
package com.homes.property.storage;

import java.io.InputStream;

public interface MediaStorageService {

    StoredMedia upload(
            InputStream inputStream,
            String originalFilename,
            String contentType,
            String resourceType
    );

    void delete(String storageKey, String resourceType);
}
