package OpenStore.OpenStore.controller.web;

import OpenStore.OpenStore.dto.ProductDtos;
import OpenStore.OpenStore.service.CategoryService;
import OpenStore.OpenStore.service.JsonLd;
import OpenStore.OpenStore.service.ProductService;
import OpenStore.OpenStore.service.ReviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.security.Principal;

@Controller
@RequiredArgsConstructor
public class StorefrontController {

    private final ProductService productService;
    private final CategoryService categoryService;
    private final ReviewService reviews;
    private String baseUrl;

    @GetMapping("/")
    public String home(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String q,
            Model model
    ) {
        model.addAttribute("categories", categoryService.findAll());

        if (category != null && !category.isBlank()) {
            model.addAttribute("products", productService.findActiveByCategorySlug(category.trim()));
            model.addAttribute("selectedCategory", category.trim());
        } else if (q != null && !q.isBlank()) {
            String keyword = q.trim();
            model.addAttribute("products", productService.searchActiveByName(keyword));
            model.addAttribute("searchQuery", keyword);
        } else {
            model.addAttribute("products", productService.findAllActive());
        }

        return "index";
    }

    @GetMapping("/login")
    public String loginPage(Model model) {
        model.addAttribute("products", productService.findAllActive());
        return "login";
    }

    @GetMapping("/products")
    public String productsPage(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String q,
            Model model
    ) {
        model.addAttribute("categories", categoryService.findAll());

        if (category != null && !category.isBlank()) {
            model.addAttribute("products", productService.findActiveByCategorySlug(category.trim()));
            model.addAttribute("selectedCategory", category.trim());
        } else if (q != null && !q.isBlank()) {
            String keyword = q.trim();
            model.addAttribute("products", productService.searchActiveByName(keyword));
            model.addAttribute("searchQuery", keyword);
        } else {
            model.addAttribute("products", productService.findAllActive());
        }

        return "products"; // src/main/resources/templates/products.html
    }

    @GetMapping("/products/{id}")
    public String productDetailPage(@PathVariable Long id, Principal me, Model model) {
        var product = productService.findById(id);
        var variants = productService.findVariants(id);

        model.addAttribute("product", product);
        model.addAttribute("variants", variants);
        model.addAttribute("hasSizes", variants.stream().anyMatch(ProductDtos.VariantResponse::hasSize));
        model.addAttribute("reviewPanel", reviews.panel(id, me));
        model.addAttribute("categories", categoryService.findAll());
        model.addAttribute("related", productService.findRelated(id, product.categoryId()));

        return "product-detail"; // src/main/resources/templates/product-detail.html
    }
}
