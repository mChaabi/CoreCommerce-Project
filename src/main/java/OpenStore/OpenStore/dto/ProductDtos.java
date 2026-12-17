package OpenStore.OpenStore.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.List;

public final class ProductDtos {

    private ProductDtos() {}

    public record ProductRequest(
            @NotBlank(message = "Product name is required")
            @Size(min = 2, max = 150, message = "Product name must be between 2 and 150 characters")
            String name,

            @NotBlank(message = "SKU is required")
            @Size(min = 3, max = 60, message = "SKU must be between 3 and 60 characters")
            @Pattern(regexp = "^[A-Z0-9_-]+$", message = "SKU must contain only uppercase letters, digits, hyphens, or underscores")
            String sku,

            @Size(max = 4000, message = "Description must not exceed 4000 characters")
            String description,

            @NotNull(message = "Price is required")
            @DecimalMin(value = "0.01", inclusive = true, message = "Price must be at least 0.01")
            @DecimalMax(value = "99999999.99", inclusive = true, message = "Price exceeds maximum allowed value")
            @Digits(integer = 8, fraction = 2, message = "Price must have up to 8 integer digits and 2 decimal places")
            BigDecimal price,

            @NotNull(message = "Stock quantity is required")
            @Min(value = 0, message = "Stock quantity cannot be negative")
            @Max(value = 1_000_000, message = "Stock quantity exceeds maximum allowed value")
            Integer stockQty,

            @Size(max = 500, message = "Image URL must not exceed 500 characters")
            @Pattern(
                    regexp = "^(https?://.*|/uploads/.*|/images/.*)?$",
                    message = "Image URL must be a valid http(s) URL or local /uploads/ or /images/ path"
            )
            String imageUrl,

            @NotNull(message = "Active status is required")
            Boolean active,

            @NotNull(message = "Category ID is required")
            @Positive(message = "Category ID must be a positive number")
            Long categoryId
    ) {}

    public record ProductResponse(
            Long id,
            String name,
            String sku,
            String description,
            BigDecimal price,
            Integer stockQty,
            String imageUrl,
            Boolean active,
            Long categoryId,
            String categoryName
    ) {}

    public record VariantRequest(
            @NotBlank @Size(max = 20) String size,
            @NotBlank @Size(max = 40) String color,
            @Pattern(regexp = "^#[0-9A-Fa-f]{6}$", message = "Colour must look like #c19a6b") String colorHex,
            @NotNull @Min(0) @Max(100000) Integer stock
    ) {}

    public record VariantsRequest(
            @NotEmpty @Size(max = 100) List<@Valid VariantRequest> variants
    ) {}

    public record VariantResponse(Long id, Long productId, String size, String color, String colorHex, int stock) {
        public boolean hasSize() { return !"One size".equals(size); }
        public String label() { return hasSize() ? color + " · " + size : color; }
    }
}
