package com.homes.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class MobileRefreshRequest {

    @NotBlank
    @Size(max = 512)
    private String refreshToken;
}
