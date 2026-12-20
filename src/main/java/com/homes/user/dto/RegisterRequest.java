
package com.homes.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class RegisterRequest {

    @NotBlank(message = "First name is required")
    @Size(max = 100)
    private String firstName;

    @NotBlank(message = "Last name is required")
    @Size(max = 100)
    private String lastName;

    @NotBlank(message = "Email is required")
    @Email(message = "Enter a valid email address")
    @Size(max = 255)
    private String email;

    @Size(max = 20)
    @jakarta.validation.constraints.Pattern(
            regexp = "^(\\+?[0-9]{7,19})?$",
            message = "Enter a valid phone number"
    )
    private String phoneNumber;
    @NotBlank(message = "Password is required")
    @Size(min = 8, max = 64,
            message = "Password must be between 8 and 64 characters")
    @jakarta.validation.constraints.Pattern(
            regexp = "^(?=.*[A-Za-z])(?=.*[0-9])(?=.*[^A-Za-z0-9\\s]).{8,64}$",
            message = "Password must contain at least one letter, one number and one special character"
    )
    private String password;
}
