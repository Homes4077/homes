
package com.homes.user.model;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
public class User {

    private UUID id;

    private String firstName;
    private String lastName;
    private String email;
    private String phoneNumber;

    private String passwordHash;

    private boolean active;

    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
}
