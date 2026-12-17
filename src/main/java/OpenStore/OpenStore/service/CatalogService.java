package OpenStore.OpenStore.service;

import OpenStore.OpenStore.dto.ProductDtos;
import OpenStore.OpenStore.entity.Product;
import OpenStore.OpenStore.entity.ProductVariant;
import OpenStore.OpenStore.mapper.ProductMapper;
import OpenStore.OpenStore.repository.ProductRepository;
import OpenStore.OpenStore.repository.ProductVariantRepository;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import jakarta.persistence.criteria.Predicate;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CatalogService {

    public static final int PAGE_SIZE = 12;

    private final ProductRepository products;
    private final ProductVariantRepository variants;
    private final ProductMapper mapper;

    public record Query(String q, String category, BigDecimal minPrice, BigDecimal maxPrice,
                        List<String> sizes, List<String> colors, String sort) {}

    public record ColorOption(String name, String hex) {}

    public record Facets(List<String> sizes, List<ColorOption> colors, BigDecimal minPrice, BigDecimal maxPrice) {}

    public Page<ProductDtos.ProductResponse> search(Query query, int page) {
        Sort sort = switch (query.sort()) {
            case "price_asc" -> Sort.by("price").ascending().and(Sort.by("id").descending());
            case "price_desc" -> Sort.by("price").descending().and(Sort.by("id").descending());
            case "name" -> Sort.by("name").ascending();
            default -> Sort.by("id").descending();                       // newest first
        };
        return products.findAll(spec(query), PageRequest.of(Math.max(page, 0), PAGE_SIZE, sort))
                .map(mapper::toResponse);
    }

    public Facets facets() {
        var colors = variants.findAvailableColors().stream()
                .map(row -> new ColorOption((String) row[0], (String) row[1])).toList();
        return new Facets(variants.findAvailableSizes(), colors, products.findMinPrice(), products.findMaxPrice());
    }

    private Specification<Product> spec(Query f) {
        return (root, cq, cb) -> {
            List<Predicate> all = new ArrayList<>();
            all.add(cb.isTrue(root.get("active")));

            if (!f.category().isBlank()) all.add(cb.equal(root.get("category").get("slug"), f.category().trim()));
            if (!f.q().isBlank()) {
                String like = "%" + f.q().trim().toLowerCase(Locale.ROOT)
                        .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
                all.add(cb.like(cb.lower(root.get("name")), like, '\\'));
            }
            if (f.minPrice() != null) all.add(cb.greaterThanOrEqualTo(root.get("price"), f.minPrice()));
            if (f.maxPrice() != null) all.add(cb.lessThanOrEqualTo(root.get("price"), f.maxPrice()));

            if (!f.sizes().isEmpty() || !f.colors().isEmpty()) {
                Subquery<Long> sub = cq.subquery(Long.class);
                Root<ProductVariant> v = sub.from(ProductVariant.class);
                List<Predicate> on = new ArrayList<>();
                on.add(cb.equal(v.get("product"), root));
                on.add(cb.greaterThan(v.get("stockQty"), 0));
                if (!f.sizes().isEmpty()) on.add(v.get("size").in(f.sizes()));
                if (!f.colors().isEmpty()) on.add(v.get("color").in(f.colors()));
                all.add(cb.exists(sub.select(v.get("id")).where(on.toArray(Predicate[]::new))));
            }
            return cb.and(all.toArray(Predicate[]::new));
        };
    }
}
