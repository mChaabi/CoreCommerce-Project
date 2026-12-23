package OpenStore.OpenStore.service;

import OpenStore.OpenStore.dto.ProductDtos;
import OpenStore.OpenStore.entity.Category;
import OpenStore.OpenStore.entity.Product;
import OpenStore.OpenStore.entity.ProductVariant;
import OpenStore.OpenStore.exception.DuplicateResourceException;
import OpenStore.OpenStore.exception.ResourceNotFoundException;
import OpenStore.OpenStore.mapper.ProductMapper;
import OpenStore.OpenStore.repository.ProductRepository;
import OpenStore.OpenStore.repository.ProductVariantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryService categoryService;
    private final ProductMapper productMapper;
    private final ProductVariantRepository variantRepository;

    public List<ProductDtos.ProductResponse> findActiveByCategorySlug(String slug) {
        return productRepository.findByActiveTrueAndCategory_SlugOrderByNameAsc(slug).stream()
                .map(productMapper::toResponse)
                .toList();
    }

    public List<ProductDtos.ProductResponse> findRelated(Long productId, Long categoryId) {
        return productRepository.findTop4ByActiveTrueAndCategory_IdAndIdNotOrderByIdDesc(categoryId, productId)
                .stream().map(productMapper::toResponse).toList();
    }

    public List<ProductDtos.ProductResponse> findAllForAdmin() {
        return productRepository.findAllWithCategory().stream().map(productMapper::toResponse).toList();
    }

    public boolean categoryHasProducts(Long categoryId) {
        return productRepository.existsByCategory_Id(categoryId);
    }

    @Transactional
    public void setActive(Long id, boolean active) {
        getProductEntity(id).setActive(active);
    }

    @Transactional
    public void updateVariantStock(Long productId, Long variantId, int stock) {
        ownedVariant(productId, variantId).setStockQty(Math.max(0, Math.min(stock, 100_000)));
    }

    @Transactional
    public void deleteVariant(Long productId, Long variantId) {
        variantRepository.delete(ownedVariant(productId, variantId));
        variantRepository.flush();          // fails here if the size was already ordered
    }

    // A variant is only editable through its own product, so one product's URL can't change another's
    private ProductVariant ownedVariant(Long productId, Long variantId) {
        return variantRepository.findById(variantId)
                .filter(v -> v.getProduct().getId().equals(productId))
                .orElseThrow(() -> new ResourceNotFoundException("Variant", "id", variantId));
    }

    public List<ProductDtos.ProductResponse> searchActiveByName(String keyword) {
        return productRepository.findByActiveTrueAndNameContainingIgnoreCase(keyword).stream()
                .map(productMapper::toResponse)
                .toList();
    }

    public ProductDtos.ProductResponse findById(Long id) {
        Product product = productRepository.findByIdWithCategory(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", id));
        return productMapper.toResponse(product);
    }

    public List<ProductDtos.ProductResponse> findLowStock(int threshold) {
        return productRepository.findByActiveTrueAndStockQtyLessThanEqual(threshold).stream()
                .map(productMapper::toResponse)
                .toList();
    }

    @Transactional
    public ProductDtos.ProductResponse create(ProductDtos.ProductRequest request) {
        String normalizedSku = request.sku().trim().toUpperCase();
        if (productRepository.findBySku(normalizedSku).isPresent()) {
            throw new DuplicateResourceException("Product already exists with SKU: " + normalizedSku);
        }

        Category category = categoryService.getCategoryEntity(request.categoryId());
        Product saved = productRepository.save(productMapper.toEntity(request, category));
        return productMapper.toResponse(saved);
    }

    @Transactional
    public ProductDtos.ProductResponse update(Long id, ProductDtos.ProductRequest request) {
        Product product = getProductEntity(id);
        String normalizedSku = request.sku().trim().toUpperCase();

        productRepository.findBySku(normalizedSku)
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new DuplicateResourceException("Product already exists with SKU: " + normalizedSku);
                });

        Category category = categoryService.getCategoryEntity(request.categoryId());
        productMapper.updateEntity(request, category, product);
        return productMapper.toResponse(product);
    }

    @Transactional
    public void deactivate(Long id) {
        Product product = getProductEntity(id);
        product.setActive(false);
    }

    public Product getProductEntity(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", id));
    }

    public List<ProductDtos.VariantResponse> findVariants(Long productId) {
        return variantRepository.findByProduct_IdOrderByIdAsc(productId).stream().map(this::toVariant).toList();
    }

    public ProductDtos.VariantResponse findVariant(Long id) {
        return variantRepository.findById(id).map(this::toVariant)
                .orElseThrow(() -> new ResourceNotFoundException("Variant", "id", id));
    }

    private ProductDtos.VariantResponse toVariant(ProductVariant v) {
        return new ProductDtos.VariantResponse(v.getId(), v.getProduct().getId(), v.getSize(),
                v.getColor(), v.getColorHex(), v.getStockQty());
    }

    public List<ProductDtos.ProductResponse> findAllActive() {
        return productRepository.findByActiveTrueOrderByNameAsc().stream()
                .map(productMapper::toResponse)
                .toList();
    }

    @Transactional
    public int decreaseVariantStockAtomic(Long variantId, int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive");
        }
        return variantRepository.decrementStockIfAvailable(variantId, quantity);
    }

    @Transactional
    public List<ProductDtos.VariantResponse> addVariants(Long productId, List<ProductDtos.VariantRequest> requests) {
        Product product = getProductEntity(productId);
        List<ProductVariant> saved = new ArrayList<>();
        for (ProductDtos.VariantRequest r : requests) {
            String size = r.size().trim();
            String color = r.color().trim();
            ProductVariant variant = variantRepository.findByProduct_IdAndSizeAndColor(productId, size, color)
                    .orElseGet(() -> ProductVariant.builder().product(product).size(size).color(color).build());
            variant.setColorHex(r.colorHex());
            variant.setStockQty(r.stock());
            saved.add(variantRepository.save(variant));
        }
        return saved.stream().map(this::toVariant).toList();
    }
}
