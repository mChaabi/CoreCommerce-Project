package OpenStore.OpenStore.controller.web;

import OpenStore.OpenStore.dto.CategoryDtos;
import OpenStore.OpenStore.service.CatalogService;
import OpenStore.OpenStore.service.CategoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.util.UriComponentsBuilder;

import java.math.BigDecimal;
import java.util.List;

@Controller
@RequiredArgsConstructor
public class CatalogController {

    private final CatalogService catalog;
    private final CategoryService categories;

    @GetMapping("/shop")
    public String shop(@RequestParam(defaultValue = "") String q,
                       @RequestParam(defaultValue = "") String category,
                       @RequestParam(required = false) BigDecimal min,
                       @RequestParam(required = false) BigDecimal max,
                       @RequestParam(required = false) List<String> size,
                       @RequestParam(required = false) List<String> color,
                       @RequestParam(defaultValue = "newest") String sort,
                       @RequestParam(defaultValue = "0") int page,
                       Model model) {
        List<String> sizes = clean(size), colors = clean(color);
        var query = new CatalogService.Query(q, category, min, max, sizes, colors, sort);

        model.addAttribute("page", catalog.search(query, page));
        model.addAttribute("facets", catalog.facets());
        model.addAttribute("title", categories.findAll().stream()
                .filter(c -> c.slug().equals(category.trim()))
                .map(CategoryDtos.CategoryResponse::name).findFirst().orElse("All products"));
        model.addAttribute("q", q);
        model.addAttribute("category", category);
        model.addAttribute("min", min);
        model.addAttribute("max", max);
        model.addAttribute("sort", sort);
        model.addAttribute("selectedSizes", sizes);
        model.addAttribute("selectedColors", colors);
        model.addAttribute("filtered", !q.isBlank() || min != null || max != null || !sizes.isEmpty() || !colors.isEmpty());
        model.addAttribute("base", base(q, category, min, max, sizes, colors, sort));
        return "shop";
    }

    // Keeps the lists short and tidy so nobody can send thousands of filter values
    private static List<String> clean(List<String> values) {
        if (values == null) return List.of();
        return values.stream().map(String::trim).filter(s -> !s.isEmpty() && s.length() <= 40)
                .distinct().limit(20).toList();
    }

    // The current filters as a link, so "Previous" and "Load more" keep them. It always contains '?'.
    private static String base(String q, String category, BigDecimal min, BigDecimal max,
                               List<String> sizes, List<String> colors, String sort) {
        var url = UriComponentsBuilder.fromPath("/shop").queryParam("sort", sort);
        if (!q.isBlank()) url.queryParam("q", q.trim());
        if (!category.isBlank()) url.queryParam("category", category.trim());
        if (min != null) url.queryParam("min", min.toPlainString());
        if (max != null) url.queryParam("max", max.toPlainString());
        sizes.forEach(s -> url.queryParam("size", s));
        colors.forEach(c -> url.queryParam("color", c));
        return url.build().encode().toUriString();
    }
}
