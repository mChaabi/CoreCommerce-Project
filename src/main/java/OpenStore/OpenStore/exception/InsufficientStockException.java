package OpenStore.OpenStore.exception;

public class InsufficientStockException extends StoreException {

    private final Long productId;
    private final int requestedQuantity;

    public InsufficientStockException(Long productId, int requestedQuantity) {
        super(String.format("Insufficient stock for product ID %d (requested: %d)", productId, requestedQuantity));
        this.productId = productId;
        this.requestedQuantity = requestedQuantity;
    }

    public Long getProductId() {
        return productId;
    }

    public int getRequestedQuantity() {
        return requestedQuantity;
    }
}
