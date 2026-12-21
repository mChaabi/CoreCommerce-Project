package OpenStore.OpenStore.controller.api;

import OpenStore.OpenStore.dto.CategoryDtos;
import OpenStore.OpenStore.dto.ProductDtos;
import OpenStore.OpenStore.service.CategoryService;
import OpenStore.OpenStore.service.ProductService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminDashboardApiController {

    private final ProductService productService;
    private final CategoryService categoryService;

    // --- CATEGORIES ---
    @GetMapping("/categories")
    public List<?> getCategories() {
        return categoryService.findAll();
    }

    @PostMapping("/categories")
    public ResponseEntity<CategoryDtos.CategoryResponse> createCategory(
            @Valid @RequestBody CategoryDtos.CategoryRequest req) {
        return ResponseEntity.ok(categoryService.create(req));
    }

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

    public record CategoryCreateRequest(String name, String description) {}
}