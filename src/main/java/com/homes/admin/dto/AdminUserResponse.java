package com.homes.admin.dto;

import com.homes.user.model.Role;
import lombok.Builder;
import lombok.Getter;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Getter
@Builder
public class AdminUserResponse {

    private UUID id;
    private String firstName;
    private String lastName;
    private String email;
    private String phoneNumber;
    private boolean active;
    private List<Role> roles;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
}
