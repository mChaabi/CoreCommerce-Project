package OpenStore.OpenStore.controller.web;

import OpenStore.OpenStore.entity.ContactMessage;
import OpenStore.OpenStore.repository.ContactMessageRepository;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Locale;

@Controller
@RequiredArgsConstructor
public class ContactController {

    private final ContactMessageRepository contactMessageRepository;
    private final MessageSource messageSource;

    @GetMapping("/help")
    public String help() {
        return "help";
    }

    @PostMapping("/contact")
    public String send(@RequestParam String name,
                       @RequestParam String email,
                       @RequestParam String message,
                       @RequestParam(defaultValue = "") String phone,
                       @RequestParam(defaultValue = "") String website,
                       HttpSession session,
                       Locale locale,
                       RedirectAttributes flash) {
        long now = System.currentTimeMillis();
        Long last = (Long) session.getAttribute("lastContact");
        boolean valid = !name.isBlank()
                && email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")
                && !message.isBlank()
                && name.length() <= 100
                && email.length() <= 150
                && message.length() <= 2000;

        if (!website.isBlank()) {
            flash.addFlashAttribute("sent", messageSource.getMessage("msg.contactThanks", null, locale));
        } else if (last != null && now - last < 30_000) {
            flash.addFlashAttribute("sent", messageSource.getMessage("msg.contactWait", null, locale));
        } else if (!valid) {
            flash.addFlashAttribute("sent", messageSource.getMessage("msg.contactInvalid", null, locale));
        } else {
            String tel = phone.replaceAll("[^0-9+ ]", "").trim();
            contactMessageRepository.save(ContactMessage.builder()
                    .name(name.trim())
                    .email(email.trim())
                    .phone(tel.length() > 30 ? tel.substring(0, 30) : tel)
                    .message(message.trim())
                    .build());
            session.setAttribute("lastContact", now);
            flash.addFlashAttribute("sent", messageSource.getMessage("msg.contactThanks", null, locale));
        }
        return "redirect:/";
    }
}