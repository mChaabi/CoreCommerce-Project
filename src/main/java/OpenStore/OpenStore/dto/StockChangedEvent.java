package OpenStore.OpenStore.dto;

public record StockChangedEvent(Long variantId, Long productId, String product, String label,
                                int delta, int stock, String source) {}
