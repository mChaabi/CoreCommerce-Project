package OpenStore.OpenStore.controller.web;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Slf4j
@Controller
public class ContactController {

    @PostMapping("/contact")
    public String send(@RequestParam String name, @RequestParam String email,
                       @RequestParam String message, RedirectAttributes flash) {
        boolean valid = !name.isBlank() && email.contains("@") && !message.isBlank()
                && name.length() <= 100 && email.length() <= 150 && message.length() <= 2000;
        if (valid) {
            log.info("Contact from '{}' <{}>: {}", clean(name), clean(email), clean(message));
            flash.addFlashAttribute("sent", "Thank you, we will reply soon.");
        } else {
            flash.addFlashAttribute("sent", "Please fill the form correctly.");
        }
        return "redirect:/";
    }

    @GetMapping("/help")
    public String help() { return "help"; }

    // Stops a visitor from forging extra log lines
    private static String clean(String s) {
        return s.replaceAll("[\\r\\n]", " ");
    }
}
