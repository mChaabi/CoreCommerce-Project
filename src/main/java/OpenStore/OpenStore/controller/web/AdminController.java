package OpenStore.OpenStore.controller.web;

import OpenStore.OpenStore.dto.CategoryDtos;
import OpenStore.OpenStore.dto.ProductDtos;
import OpenStore.OpenStore.exception.StoreException;
import OpenStore.OpenStore.service.CategoryService;
import OpenStore.OpenStore.service.ImageStorageService;
import OpenStore.OpenStore.service.InventoryService;
import OpenStore.OpenStore.service.ProductService;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.*;

@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminController {

    private final ProductService products;
    private final CategoryService categories;
    private final ImageStorageService images;
    private final Validator validator;                       // jakarta.validation.Validator
    private final InventoryService inventory;

    @GetMapping
    public String home() { return "redirect:/admin/dashboard"; }

    // ---------- products ----------
    @GetMapping("/products")
    public String list(Model model) {
        model.addAttribute("products", products.findAllForAdmin());
        return "admin/products";
    }

    @GetMapping("/products/new")
    public String newForm(Model model) {
        fillForm(model, new ProductDtos.ProductRequest("", "", "", BigDecimal.ZERO, 0, null, true, null), null);
        return "admin/product-form";
    }

    @GetMapping("/products/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        var p = products.findById(id);
        fillForm(model, new ProductDtos.ProductRequest(p.name(), p.sku(), p.description(), p.price(),
                p.stockQty(), p.imageUrl(), p.active(), p.categoryId()), id);
        return "admin/product-form";
    }

    @PostMapping("/products")
    public String create(@Valid @ModelAttribute("productRequest") ProductDtos.ProductRequest request,
                         BindingResult result, @RequestParam(required = false) MultipartFile photo,
                         Model model, RedirectAttributes flash) {
        return save(null, request, result, photo, model, flash);
    }

    @PostMapping("/products/{id}")
    public String update(@PathVariable Long id,
                         @Valid @ModelAttribute("productRequest") ProductDtos.ProductRequest request,
                         BindingResult result, @RequestParam(required = false) MultipartFile photo,
                         Model model, RedirectAttributes flash) {
        return save(id, request, result, photo, model, flash);
    }

    @PostMapping("/products/{id}/active")
    public String setActive(@PathVariable Long id, @RequestParam boolean active) {
        products.setActive(id, active);
        return "redirect:/admin/products";
    }

    private String save(Long id, ProductDtos.ProductRequest request, BindingResult result,
                        MultipartFile photo, Model model, RedirectAttributes flash) {
        try {
            if (result.hasErrors()) throw new IllegalArgumentException(result.getAllErrors().get(0).getDefaultMessage());
            String url = images.save(photo);
            if (url != null) {
                request = new ProductDtos.ProductRequest(request.name(), request.sku(), request.description(),
                        request.price(), request.stockQty(), url, request.active(), request.categoryId());
            }
            var saved = id == null ? products.create(request) : products.update(id, request);
            flash.addFlashAttribute("ok", id == null ? "Product created. Now add its colours and sizes." : "Product saved.");
            return "redirect:/admin/products/" + saved.id() + "/edit";
        } catch (IllegalArgumentException | IOException | StoreException e) {
            model.addAttribute("error", e.getMessage());
            fillForm(model, request, id);
            return "admin/product-form";
        }
    }

    private void fillForm(Model model, ProductDtos.ProductRequest request, Long id) {
        model.addAttribute("productRequest", request);
        model.addAttribute("productId", id);
        model.addAttribute("categories", categories.findAll());
        if (id != null) model.addAttribute("variants", products.findVariants(id));
    }

    // ---------- colours and sizes ----------
    // "Black" + sizes "37,38,39" + stock 5  ->  three variants, each with 5 in stock
    @PostMapping("/products/{id}/variants")
    public String addColour(
            @PathVariable Long id,
            @RequestParam String color,
            @RequestParam(defaultValue = "#999999") String colorHex,
            @RequestParam(defaultValue = "") String sizes,
            @RequestParam int stock,
            RedirectAttributes flash
    ) {
        String cleanColor = color != null ? color.trim() : "";

        List<String> names = Arrays.stream(sizes.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .distinct()
                .limit(30)
                .toList();

        if (names.isEmpty()) {
            names = List.of("One size"); // bags: no size
        }

        List<ProductDtos.VariantRequest> requests = names.stream()
                .map(s -> new ProductDtos.VariantRequest(s, cleanColor, colorHex, stock))
                .toList();

        ConstraintViolation<ProductDtos.VariantRequest> firstViolation = null;
        for (ProductDtos.VariantRequest r : requests) {
            Set<ConstraintViolation<ProductDtos.VariantRequest>> violations = validator.validate(r);
            if (!violations.isEmpty()) {
                firstViolation = violations.iterator().next();
                break;
            }
        }

        if (firstViolation != null) {
            flash.addFlashAttribute("error", firstViolation.getMessage());
            return "redirect:/admin/products/" + id + "/edit";
        }

        products.addVariants(id, requests);
        flash.addFlashAttribute("ok", requests.size() + " size(s) saved for " + cleanColor + ".");
        return "redirect:/admin/products/" + id + "/edit";
    }

    @PostMapping("/products/{id}/variants/{variantId}/stock")
    public String stock(@PathVariable Long id, @PathVariable Long variantId, @RequestParam int stock,
                        RedirectAttributes flash) {
        inventory.set(variantId, Math.max(0, Math.min(stock, 100_000)), "ADMIN", "Edited in the web admin");
        flash.addFlashAttribute("ok", "Stock updated.");
        return "redirect:/admin/products/" + id + "/edit";
    }

    @PostMapping("/products/{id}/variants/{variantId}/delete")
    public String deleteVariant(@PathVariable Long id, @PathVariable Long variantId, RedirectAttributes flash) {
        try {
            products.deleteVariant(id, variantId);
            flash.addFlashAttribute("ok", "Size deleted.");
        } catch (DataIntegrityViolationException e) {
            flash.addFlashAttribute("error", "This size was already ordered, so it can't be deleted. Set its stock to 0 instead.");
        }
        return "redirect:/admin/products/" + id + "/edit";
    }

    // ---------- categories ----------
    @GetMapping("/categories")
    public String categoryList(Model model) {
        model.addAttribute("categories", categories.findAll());
        return "admin/categories";
    }

    @PostMapping("/categories")
    public String addCategory(@RequestParam String name, RedirectAttributes flash) {
        String clean = name.trim();
        String slug = Normalizer.normalize(clean, Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
        try {
            if (clean.length() < 2 || clean.length() > 100 || slug.isEmpty()) {
                throw new IllegalArgumentException("Category name must be 2 to 100 letters or digits");
            }
            categories.create(new CategoryDtos.CategoryRequest(clean, slug));
            flash.addFlashAttribute("ok", "Category added.");
        } catch (IllegalArgumentException | StoreException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/categories";
    }

    @PostMapping("/categories/{id}/delete")
    public String deleteCategory(@PathVariable Long id, RedirectAttributes flash) {
        if (products.categoryHasProducts(id)) {
            flash.addFlashAttribute("error", "This category still has products. Move or hide them first.");
        } else {
            categories.delete(id);
            flash.addFlashAttribute("ok", "Category deleted.");
        }
        return "redirect:/admin/categories";
    }
}
