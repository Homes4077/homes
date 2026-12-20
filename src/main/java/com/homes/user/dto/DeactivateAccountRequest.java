package com.homes.user.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DeactivateAccountRequest {

    @NotBlank(message = "Your password is required to deactivate your account")
    private String currentPassword;
}
