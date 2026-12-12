package OpenStore.OpenStore.dto;

import jakarta.validation.constraints.*;

public final class AddressDtos {

    private AddressDtos() {}

    public record AddressRequest(
            @NotBlank(message = "Recipient full name is required")
            @Size(min = 2, max = 120, message = "Full name must be between 2 and 120 characters")
            String fullName,

            @NotBlank(message = "Phone number is required")
            @Size(min = 6, max = 30, message = "Phone number must be between 6 and 30 characters")
            @Pattern(regexp = "^[+]?[0-9\\s()-]{6,30}$", message = "Phone number format is invalid")
            String phone,

            @NotBlank(message = "Street address is required")
            @Size(min = 4, max = 255, message = "Street address must be between 4 and 255 characters")
            String street,

            @NotBlank(message = "City is required")
            @Size(min = 2, max = 100, message = "City must be between 2 and 100 characters")
            String city,

            @Size(max = 20, message = "Postal code must not exceed 20 characters")
            @Pattern(regexp = "^[A-Za-z0-9\\s-]{0,20}$", message = "Postal code format is invalid")
            String postalCode,

            @NotBlank(message = "Country is required")
            @Size(min = 2, max = 100, message = "Country must be between 2 and 100 characters")
            String country,

            @NotNull(message = "Default address flag is required")
            Boolean isDefault
    ) {}

    public record AddressResponse(
            Long id,
            String fullName,
            String phone,
            String street,
            String city,
            String postalCode,
            String country,
            Boolean isDefault
    ) {}
}
