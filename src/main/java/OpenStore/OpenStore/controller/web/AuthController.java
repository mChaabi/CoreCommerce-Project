package OpenStore.OpenStore.controller.web;

import OpenStore.OpenStore.dto.UserDtos;
import OpenStore.OpenStore.exception.DuplicateResourceException;
import OpenStore.OpenStore.service.ProductService;
import OpenStore.OpenStore.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Locale;

@Controller
@RequiredArgsConstructor
public class AuthController {

    private final ProductService products;
    private final UserService users;
    private final MessageSource messages;

    @GetMapping("/login")
    public String login(Model model) {
        model.addAttribute("products", products.searchActiveByName(""));
        return "login";
    }

    @GetMapping("/register")
    public String registerPage() { return "redirect:/login#register"; }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute UserDtos.RegisterUserRequest request, BindingResult result,
                           Locale locale, RedirectAttributes flash) {
        String error = null;
        if (result.hasErrors()) {
            String field = result.getFieldErrors().isEmpty() ? "fullName" : result.getFieldErrors().get(0).getField();
            error = messages.getMessage("auth.err." + field, null, locale);
        } else {
            try {
                users.register(request);
            } catch (DuplicateResourceException e) {
                error = messages.getMessage("auth.exists", null, locale);
            }
        }
        flash.addFlashAttribute("email", request.email());
        if (error != null) {
            flash.addFlashAttribute("registerError", error);
            flash.addFlashAttribute("name", request.fullName());
            return "redirect:/login#register";
        }
        flash.addFlashAttribute("registered", messages.getMessage("auth.registered", null, locale));
        return "redirect:/login";
    }
}
