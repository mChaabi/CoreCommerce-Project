package OpenStore.OpenStore.controller.api;

import OpenStore.OpenStore.dto.ProductDtos;
import OpenStore.OpenStore.service.ProductService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
public class ProductApiController {

    private final ProductService productService;

    @GetMapping
    public ResponseEntity<List<ProductDtos.ProductResponse>> listProducts(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String keyword
    ) {
        if (category != null && !category.isBlank()) {
            return ResponseEntity.ok(productService.findActiveByCategorySlug(category.trim()));
        }
        String query = keyword != null ? keyword.trim() : "";
        return ResponseEntity.ok(productService.searchActiveByName(query));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProductDtos.ProductResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(productService.findById(id));
    }

    @GetMapping("/low-stock")
    public ResponseEntity<List<ProductDtos.ProductResponse>> getLowStock(@RequestParam(defaultValue = "5") int threshold) {
        return ResponseEntity.ok(productService.findLowStock(threshold));
    }

    @PostMapping
    public ResponseEntity<ProductDtos.ProductResponse> create(@Valid @RequestBody ProductDtos.ProductRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(productService.create(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ProductDtos.ProductResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody ProductDtos.ProductRequest request
    ) {
        return ResponseEntity.ok(productService.update(id, request));
    }

    @PostMapping("/{id}/variants")
    public ResponseEntity<List<ProductDtos.VariantResponse>> addVariants(
            @PathVariable Long id, @Valid @RequestBody ProductDtos.VariantsRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(productService.addVariants(id, request.variants()));
    }

    @PatchMapping("/{id}/deactivate")
    public ResponseEntity<Void> deactivate(@PathVariable Long id) {
        productService.deactivate(id);
        return ResponseEntity.noContent().build();
    }
}
