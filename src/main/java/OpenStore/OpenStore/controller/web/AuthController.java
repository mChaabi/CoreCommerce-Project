package OpenStore.OpenStore.controller.web;

import OpenStore.OpenStore.dto.UserDtos;
import OpenStore.OpenStore.exception.DuplicateResourceException;
import OpenStore.OpenStore.service.ProductService;
import OpenStore.OpenStore.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
public class AuthController {

    private final ProductService products;
    private final UserService users;

    @GetMapping("/login")
    public String login(Model model) {
        model.addAttribute("products", products.searchActiveByName(""));
        return "login";
    }

    @GetMapping("/register")
    public String registerPage() { return "redirect:/login#register"; }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute UserDtos.RegisterUserRequest request, BindingResult result,
                           RedirectAttributes flash) {
        String error = null;
        if (result.hasErrors()) {
            error = result.getAllErrors().get(0).getDefaultMessage();
        } else {
            try {
                users.register(request);
            } catch (DuplicateResourceException e) {
                error = "This email already has an account. Please sign in.";
            }
        }
        flash.addFlashAttribute("email", request.email());
        if (error != null) {
            flash.addFlashAttribute("registerError", error);
            flash.addFlashAttribute("name", request.fullName());
            return "redirect:/login#register";               // back to the create-account side, with your answers kept
        }
        flash.addFlashAttribute("registered", "Your account is ready. Please sign in.");
        return "redirect:/login";
    }
}
