package OpenStore.OpenStore.controller.web;

import OpenStore.OpenStore.service.ImageStorageService;
import OpenStore.OpenStore.service.SettingsService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/admin/settings")
@RequiredArgsConstructor
public class AdminSettingsController {

    private final SettingsService settings;
    private final ImageStorageService images;

    @GetMapping
    public String page(Model model) {
        model.addAttribute("themes", SettingsService.THEMES);
        model.addAttribute("current", settings.theme().id());
        model.addAttribute("s", settings.all());
        return "admin/settings";
    }

    @PostMapping
    public String save(@RequestParam String theme,
                       @RequestParam(defaultValue = "") String announcement,
                       @RequestParam(defaultValue = "") String announcementLink,
                       @RequestParam(defaultValue = "") String aboutTitle,
                       @RequestParam(defaultValue = "") String aboutText,
                       @RequestParam(required = false) MultipartFile aboutPhoto,
                       @RequestParam(defaultValue = "false") boolean removePhoto,
                       @RequestParam String whatsapp, @RequestParam int returnDays,
                       @RequestParam Map<String, String> form,
                       RedirectAttributes flash) {
        try {
            String phone = whatsapp.replaceAll("\\D", ""), link = announcementLink.trim();
            if (phone.length() < 8 || phone.length() > 15)
                throw new IllegalArgumentException("WhatsApp number: 8 to 15 digits with the country code, like 212600171536");
            if (returnDays < 0 || returnDays > 60) throw new IllegalArgumentException("Return days: 0 to 60");
            if (announcement.trim().length() > 140) throw new IllegalArgumentException("Announcement: 140 characters at most");
            if (aboutTitle.trim().length() > 80 || aboutText.trim().length() > 1500)
                throw new IllegalArgumentException("About: title 80 and text 1500 characters at most");
            boolean local = link.startsWith("/") && !link.startsWith("//");
            if (!link.isEmpty() && !local && !link.startsWith("https://"))
                throw new IllegalArgumentException("The announcement link must start with / or https://");

            Map<String, String> changes = new HashMap<>();
            changes.put("theme", settings.theme().id().equals(theme) || SettingsService.THEMES.stream().anyMatch(t -> t.id().equals(theme)) ? theme : "emerald");
            changes.put("announcement", announcement.trim());
            changes.put("announcementLink", link);
            changes.put("aboutTitle", aboutTitle.trim());
            changes.put("aboutText", aboutText.trim());
            changes.put("whatsapp", phone);
            changes.put("returnDays", String.valueOf(returnDays));
            String photo = images.save(aboutPhoto, 2200);
            if (photo != null) changes.put("aboutImage", photo);
            else if (removePhoto) changes.put("aboutImage", "");
            for (String lang : List.of("fr", "ar")) {
                for (String key : List.of("announcement", "aboutTitle", "aboutText")) {
                    String value = form.getOrDefault(key + "_" + lang, "").trim();
                    if (value.length() > ("aboutText".equals(key) ? 1500 : 140)) throw new IllegalArgumentException("Text is too long: " + key + "_" + lang);
                    changes.put(key + "_" + lang, value);
                }
            }
            settings.save(changes);
            flash.addFlashAttribute("ok", "Settings saved.");
        } catch (IllegalArgumentException | IOException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/settings";
    }
}
