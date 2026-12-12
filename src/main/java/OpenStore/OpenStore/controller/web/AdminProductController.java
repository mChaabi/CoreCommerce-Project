package OpenStore.OpenStore.controller.web;

import OpenStore.OpenStore.dto.ProductDtos;
import OpenStore.OpenStore.service.CategoryService;
import OpenStore.OpenStore.service.ProductService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;

@Controller
@RequestMapping("/admin/products")
@RequiredArgsConstructor
public class AdminProductController {

    private final ProductService productService;
    private final CategoryService categoryService;

    @GetMapping
    public String listProducts(@RequestParam(defaultValue = "") String q, Model model) {
        model.addAttribute("products", productService.searchActiveByName(q.trim()));
        model.addAttribute("searchQuery", q.trim());
        return "admin/products";
    }

    @GetMapping("/new")
    public String newProductForm(Model model) {
        ProductDtos.ProductRequest emptyRequest = new ProductDtos.ProductRequest(
                "", "", "", BigDecimal.ZERO, 0, null, true, null
        );
        model.addAttribute("productRequest", emptyRequest);
        model.addAttribute("categories", categoryService.findAll());
        model.addAttribute("isEdit", false);
        return "admin/product-form";
    }

    @PostMapping
    public String createProduct(
            @Valid @ModelAttribute("productRequest") ProductDtos.ProductRequest productRequest,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("categories", categoryService.findAll());
            model.addAttribute("isEdit", false);
            return "admin/product-form";
        }

        productService.create(productRequest);
        redirectAttributes.addFlashAttribute("successMessage", "Product created successfully.");
        return "redirect:/admin/products";
    }

    @GetMapping("/{id}/edit")
    public String editProductForm(@PathVariable Long id, Model model) {
        ProductDtos.ProductResponse existing = productService.findById(id);
        ProductDtos.ProductRequest formDto = new ProductDtos.ProductRequest(
                existing.name(),
                existing.sku(),
                existing.description(),
                existing.price(),
                existing.stockQty(),
                existing.imageUrl(),
                existing.active(),
                existing.categoryId()
        );
        model.addAttribute("productId", id);
        model.addAttribute("productRequest", formDto);
        model.addAttribute("categories", categoryService.findAll());
        model.addAttribute("isEdit", true);
        return "admin/product-form";
    }

    @PostMapping("/{id}")
    public String updateProduct(
            @PathVariable Long id,
            @Valid @ModelAttribute("productRequest") ProductDtos.ProductRequest productRequest,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("productId", id);
            model.addAttribute("categories", categoryService.findAll());
            model.addAttribute("isEdit", true);
            return "admin/product-form";
        }

        productService.update(id, productRequest);
        redirectAttributes.addFlashAttribute("successMessage", "Product updated successfully.");
        return "redirect:/admin/products";
    }
}
