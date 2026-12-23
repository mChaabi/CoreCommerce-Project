package OpenStore.OpenStore.controller.api;

import OpenStore.OpenStore.dto.CategoryDtos;
import OpenStore.OpenStore.dto.OrderDtos;
import OpenStore.OpenStore.dto.ProductDtos;
import OpenStore.OpenStore.enums.OrderStatus;
import OpenStore.OpenStore.service.CategoryService;
import OpenStore.OpenStore.service.InventoryService;
import OpenStore.OpenStore.service.OrderService;
import OpenStore.OpenStore.service.ProductService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminDashboardApiController {

    private final ProductService productService;
    private final CategoryService categoryService;
    private final OrderService orderService;
    private final InventoryService inventory;

    // --- CATEGORIES ---
    @GetMapping("/categories")
    public List<?> getCategories() {
        return categoryService.findAll();
    }

    @PostMapping("/categories")
    public ResponseEntity<?> createCategory(@Valid @RequestBody CategoryDtos.CategoryRequest req) {
        return ResponseEntity.ok(categoryService.create(req));
    }

    @PostMapping("/pos/sale")
    @Transactional
    public ResponseEntity<Map<String, Object>> completePosSale(@RequestBody PosSaleRequest req) {
        if (req.items() == null || req.items().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Cart is empty"));
        }
        String method = String.valueOf(req.paymentMethod()).replaceAll("[^A-Za-z ]", "");
        for (PosSaleItem item : req.items()) {
            if (item.quantity() <= 0) return ResponseEntity.badRequest().body(Map.of("error", "Quantity must be at least 1"));
            inventory.adjust(item.variantId(), -item.quantity(), "POS", "In-store sale (" + method + ")");
        }
        return ResponseEntity.ok(Map.of("status", "COMPLETED", "paymentMethod", method, "itemsSold", req.items().size()));
    }

    public record PosSaleItem(Long productId, Long variantId, int quantity) {}
    public record PosSaleRequest(List<PosSaleItem> items, String paymentMethod) {}

    @DeleteMapping("/categories/{id}")
    public ResponseEntity<Void> deleteCategory(@PathVariable Long id) {
        categoryService.delete(id);
        return ResponseEntity.noContent().build();
    }

    // --- PRODUCTS ---
    @PostMapping("/products")
    public ResponseEntity<ProductDtos.ProductResponse> createProduct(
            @Valid @RequestBody ProductDtos.ProductRequest req) {
        return ResponseEntity.ok(productService.create(req));
    }

    @GetMapping("/products")
    public List<ProductDtos.ProductResponse> getAllProducts() {
        return productService.findAllForAdmin();
    }

    @DeleteMapping("/products/{id}")
    public ResponseEntity<Void> deleteProduct(@PathVariable Long id) {
        productService.deactivate(id);
        return ResponseEntity.noContent().build();
    }

    // --- VARIANTS (Sizes, Colors, Stock per variant) --

    @GetMapping("/products/{productId}/variants")
    public List<ProductDtos.VariantResponse> getVariants(@PathVariable Long productId) {
        return productService.findVariants(productId);
    }

    @PostMapping("/products/{productId}/variants")
    public ResponseEntity<Void> saveVariants(
            @PathVariable Long productId,
            @Valid @RequestBody ProductDtos.VariantsRequest req) {
        productService.addVariants(productId, req.variants());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/dashboard")
    public Map<String, Object> getDashboardStats() {
        var products = productService.findAllForAdmin();
        var orders = orderService.findAllForAdmin(null); // adjust method name if different

        BigDecimal totalRevenue = orders.stream()
                .filter(o -> o.status() != OrderStatus.CANCELLED)
                .map(OrderDtos.OrderResponse::totalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        long pendingOrders = orders.stream()
                .filter(o -> o.status() == OrderStatus.PENDING)
                .count();

        var lowStockProducts = products.stream()
                .filter(p -> p.stockQty() != null && p.stockQty() <= 5)
                .toList();

        return Map.of(
                "totalRevenue", totalRevenue,
                "totalOrders", orders.size(),
                "pendingOrders", pendingOrders,
                "totalProducts", products.size(),
                "lowStockCount", lowStockProducts.size(),
                "lowStockProducts", lowStockProducts
        );
    }

    public record CategoryCreateRequest(String name, String description) {}
}