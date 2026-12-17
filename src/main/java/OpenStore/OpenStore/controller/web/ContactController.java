package OpenStore.OpenStore.controller.web;

import OpenStore.OpenStore.entity.ContactMessage;
import OpenStore.OpenStore.repository.ContactMessageRepository;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
public class ContactController {

    private final ContactMessageRepository messages;

    @GetMapping("/help")
    public String help() { return "help"; }

    @PostMapping("/contact")
    public String send(@RequestParam String name, @RequestParam String email, @RequestParam String message,
                       @RequestParam(defaultValue = "") String phone,
                       @RequestParam(defaultValue = "") String website,        // hidden trap: only robots fill it
                       HttpSession session, RedirectAttributes flash) {
        long now = System.currentTimeMillis();
        Long last = (Long) session.getAttribute("lastContact");
        boolean valid = !name.isBlank() && email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$") && !message.isBlank()
                && name.length() <= 100 && email.length() <= 150 && message.length() <= 2000;

        if (!website.isBlank()) {
            flash.addFlashAttribute("sent", "Thank you, we will reply soon.");   // looks like success to a robot
        } else if (last != null && now - last < 30_000) {
            flash.addFlashAttribute("sent", "Please wait a moment before sending another message.");
        } else if (!valid) {
            flash.addFlashAttribute("sent", "Please fill the form correctly.");
        } else {
            String tel = phone.replaceAll("[^0-9+ ]", "").trim();
            messages.save(ContactMessage.builder().name(name.trim()).email(email.trim())
                    .phone(tel.length() > 30 ? tel.substring(0, 30) : tel).message(message.trim()).build());
            session.setAttribute("lastContact", now);
            flash.addFlashAttribute("sent", "Thank you, we will reply soon.");
        }
        return "redirect:/";
    }
}