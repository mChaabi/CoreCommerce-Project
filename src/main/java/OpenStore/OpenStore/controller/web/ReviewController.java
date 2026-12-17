package OpenStore.OpenStore.controller.web;

import OpenStore.OpenStore.service.ReviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

@Controller
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviews;

    @PostMapping("/products/{id}/reviews")
    public String add(@PathVariable Long id, @RequestParam int rating, @RequestParam(defaultValue = "") String comment,
                      Principal me, RedirectAttributes flash) {
        try {
            reviews.add(me, id, rating, comment);
            flash.addFlashAttribute("sent", "Thank you for your review.");
        } catch (IllegalArgumentException e) {
            flash.addFlashAttribute("sent", e.getMessage());
        } catch (DataIntegrityViolationException e) {
            flash.addFlashAttribute("sent", "You already reviewed this product.");
        }
        return "redirect:/products/" + id + "#reviews";
    }

    @PostMapping("/admin/reviews/{id}/delete")           // admins only, from the /admin/** rule
    public String delete(@PathVariable Long id, @RequestParam Long productId) {
        reviews.delete(id);
        return "redirect:/products/" + productId + "#reviews";
    }
}