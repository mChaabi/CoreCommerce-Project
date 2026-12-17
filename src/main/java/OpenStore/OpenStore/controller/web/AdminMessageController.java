package OpenStore.OpenStore.controller.web;

import OpenStore.OpenStore.repository.ContactMessageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/admin/messages")
@RequiredArgsConstructor
public class AdminMessageController {

    private final ContactMessageRepository messages;

    @GetMapping
    public String list(@RequestParam(required = false) Boolean answered, Model model) {
        model.addAttribute("items", answered == null
                ? messages.findAllByOrderByCreatedAtDesc() : messages.findByAnsweredOrderByCreatedAtDesc(answered));
        model.addAttribute("filter", answered);
        model.addAttribute("openCount", messages.countByAnswered(false));
        return "admin/messages";
    }

    @PostMapping("/{id}/answered")
    public String mark(@PathVariable Long id, @RequestParam boolean answered) {
        messages.findById(id).ifPresent(m -> { m.setAnswered(answered); messages.save(m); });
        return "redirect:/admin/messages";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id) {
        messages.deleteById(id);
        return "redirect:/admin/messages";
    }
}
