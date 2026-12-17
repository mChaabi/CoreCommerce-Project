package OpenStore.OpenStore.mapper;

import OpenStore.OpenStore.dto.ProductDtos;
import OpenStore.OpenStore.entity.Category;
import OpenStore.OpenStore.entity.Product;
import org.springframework.stereotype.Component;

@Component
public class ProductMapper {

    public Product toEntity(ProductDtos.ProductRequest request, Category category) {
        return Product.builder()
                .name(request.name().trim())
                .sku(request.sku().trim().toUpperCase())
                .description(request.description() != null ? request.description().trim() : null)
                .price(request.price())
                .stockQty(request.stockQty())
                .imageUrl(request.imageUrl() != null && !request.imageUrl().isBlank() ? request.imageUrl().trim() : null)
                .active(request.active())
                .category(category)
                .build();
    }

    public void updateEntity(ProductDtos.ProductRequest request, Category category, Product product) {
        product.setName(request.name().trim());
        product.setSku(request.sku().trim().toUpperCase());
        product.setDescription(request.description() != null ? request.description().trim() : null);
        product.setPrice(request.price());
        product.setStockQty(request.stockQty());
        product.setImageUrl(request.imageUrl() != null && !request.imageUrl().isBlank() ? request.imageUrl().trim() : null);
        product.setActive(request.active());
        product.setCategory(category);
    }

    public ProductDtos.ProductResponse toResponse(Product product) {
        Category category = product.getCategory();
        Integer stock = product.getVariantStock() != null
                ? product.getVariantStock()
                : product.getStockQty();

        return new ProductDtos.ProductResponse(
                product.getId(),
                product.getName(),
                product.getSku(),
                product.getDescription(),
                product.getPrice(),
                stock,
                product.getImageUrl(),
                product.getActive(),
                category != null ? category.getId() : null,
                category != null ? category.getName() : null
        );
    }
}
