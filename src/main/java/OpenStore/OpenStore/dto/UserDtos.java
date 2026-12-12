package OpenStore.OpenStore.dto;

import OpenStore.OpenStore.enums.Role;
import jakarta.validation.constraints.*;

import java.time.LocalDateTime;

public final class UserDtos {

    private UserDtos() {}

    public record RegisterUserRequest(
            @NotBlank(message = "Full name is required")
            @Size(min = 2, max = 120, message = "Full name must be between 2 and 120 characters")
            @Pattern(regexp = "^[\\p{L} .'-]+$", message = "Full name contains invalid characters")
            String fullName,

            @NotBlank(message = "Email is required")
            @Email(message = "Must be a valid email address")
            @Size(max = 150, message = "Email must not exceed 150 characters")
            String email,

            @NotBlank(message = "Password is required")
            @Size(min = 8, max = 100, message = "Password must be between 8 and 100 characters")
            @Pattern(
                    regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).+$",
                    message = "Password must contain at least one lowercase letter, one uppercase letter, and one digit"
            )
            String password
    ) {}

    public record UpdateUserProfileRequest(
            @NotBlank(message = "Full name is required")
            @Size(min = 2, max = 120, message = "Full name must be between 2 and 120 characters")
            @Pattern(regexp = "^[\\p{L} .'-]+$", message = "Full name contains invalid characters")
            String fullName,

            @NotBlank(message = "Email is required")
            @Email(message = "Must be a valid email address")
            @Size(max = 150, message = "Email must not exceed 150 characters")
            String email
    ) {}

    public record UserResponse(
            Long id,
            String fullName,
            String email,
            Role role,
            LocalDateTime createdAt
    ) {}
}
