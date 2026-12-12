package OpenStore.OpenStore.controller.web;

import OpenStore.OpenStore.service.CategoryService;
import OpenStore.OpenStore.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequiredArgsConstructor
public class StorefrontController {

    private final ProductService productService;
    private final CategoryService categoryService;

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
        } else {
            String keyword = q != null ? q.trim() : "";
            model.addAttribute("products", productService.searchActiveByName(keyword));
            model.addAttribute("searchQuery", keyword);
        }

        return "index"; // src/main/resources/templates/index.html
    }

    @GetMapping("/products/{id}")
    public String productDetail(@PathVariable Long id, Model model) {
        model.addAttribute("product", productService.findById(id));
        model.addAttribute("categories", categoryService.findAll());
        return "product-detail"; // src/main/resources/templates/product-detail.html
    }
}
