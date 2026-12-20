package com.homes.admin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ModerationRequest {

    @NotBlank(message = "A moderation reason is required")
    @Size(max = 1000, message = "Moderation reason cannot exceed 1000 characters")
    private String reason;
}