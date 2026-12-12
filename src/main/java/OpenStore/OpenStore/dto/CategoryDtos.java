package OpenStore.OpenStore.dto;

import jakarta.validation.constraints.*;

public final class CategoryDtos {

    private CategoryDtos() {}

    public record CategoryRequest(
            @NotBlank(message = "Category name is required")
            @Size(min = 2, max = 100, message = "Category name must be between 2 and 100 characters")
            String name,

            @NotBlank(message = "Slug is required")
            @Size(min = 2, max = 120, message = "Slug must be between 2 and 120 characters")
            @Pattern(regexp = "^[a-z0-9]+(?:-[a-z0-9]+)*$", message = "Slug must be lowercase letters, numbers, and hyphens only")
            String slug
    ) {}

    public record CategoryResponse(
            Long id,
            String name,
            String slug
    ) {}
}
