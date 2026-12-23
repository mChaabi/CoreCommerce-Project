package OpenStore.OpenStore.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public final class InventoryDtos {
    private InventoryDtos() {}

    public record Row(Long variantId, Long productId, String product, String sku, String category, String imageUrl,
                      String color, String colorHex, String size, int stock, boolean active) {}

    public record Movement(Long id, String product, String label, int delta, int stockAfter,
                           String source, String reason, LocalDateTime at) {}

    public record AdjustRequest(@NotNull @Min(-100000) @Max(100000) Integer delta, @Size(max = 120) String reason) {}

    public record SetRequest(@NotNull @Min(0) @Max(100000) Integer stock, @Size(max = 120) String reason) {}
}