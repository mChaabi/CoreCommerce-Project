package OpenStore.OpenStore.controller.web;

import OpenStore.OpenStore.service.ReviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.util.Locale;

@Controller
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviews;
    private final MessageSource messages;

    @PostMapping("/products/{id}/reviews")
    public String add(@PathVariable Long id, @RequestParam int rating, @RequestParam(defaultValue = "") String comment,
                      Principal me, Locale locale, RedirectAttributes flash) {
        try {
            reviews.add(me, id, rating, comment);
            flash.addFlashAttribute("sent", messages.getMessage("msg.reviewThanks", null, locale));
        } catch (IllegalArgumentException e) {
            flash.addFlashAttribute("sent", messages.getMessage(e.getMessage(), null, locale));   // the message is a key
        } catch (DataIntegrityViolationException e) {
            flash.addFlashAttribute("sent", messages.getMessage("review.err.already", null, locale));
        }
        return "redirect:/products/" + id + "#reviews";
    }

    @PostMapping("/admin/reviews/{id}/delete")           // admins only, from the /admin/** rule
    public String delete(@PathVariable Long id, @RequestParam Long productId) {
        reviews.delete(id);
        return "redirect:/products/" + productId + "#reviews";
    }
}