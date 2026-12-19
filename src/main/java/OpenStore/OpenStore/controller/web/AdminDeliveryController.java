package OpenStore.OpenStore.controller.web;

import OpenStore.OpenStore.entity.DeliveryZone;
import OpenStore.OpenStore.repository.DeliveryZoneRepository;
import OpenStore.OpenStore.service.DeliveryService;
import OpenStore.OpenStore.service.SettingsService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;

@Controller
@RequestMapping("/admin/delivery")
@RequiredArgsConstructor
public class AdminDeliveryController {

    private static final BigDecimal MAX = new BigDecimal("100000");

    private final DeliveryZoneRepository zones;
    private final SettingsService settings;

    @GetMapping
    public String page(Model model) {
        model.addAttribute("zones", zones.findAllByOrderByCityNameAsc());
        model.addAttribute("freeFrom", settings.decimal("freeFrom"));
        model.addAttribute("defaultFee", settings.decimal("defaultFee"));
        return "admin/delivery";
    }

    @PostMapping("/rules")
    public String rules(@RequestParam BigDecimal freeFrom, @RequestParam BigDecimal defaultFee, RedirectAttributes flash) {
        try {
            settings.save(Map.of("freeFrom", money(freeFrom).toPlainString(), "defaultFee", money(defaultFee).toPlainString()));
            flash.addFlashAttribute("ok", "Delivery rules saved.");
        } catch (IllegalArgumentException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/delivery";
    }

    @PostMapping("/zones")
    public String add(@RequestParam String city, @RequestParam BigDecimal fee, RedirectAttributes flash) {
        try {
            String name = city.trim(), key = DeliveryService.key(name);
            if (name.length() < 2 || name.length() > 80 || key.isEmpty())
                throw new IllegalArgumentException("Write the city with letters a to z, for example Tetouan");
            DeliveryZone zone = zones.findByCityKey(key).orElseGet(() -> DeliveryZone.builder().cityKey(key).build());
            zone.setCityName(name);
            zone.setFee(money(fee));
            zones.save(zone);
            flash.addFlashAttribute("ok", name + " saved.");
        } catch (IllegalArgumentException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/delivery";
    }

    @PostMapping("/zones/{id}/fee")
    public String fee(@PathVariable Long id, @RequestParam BigDecimal fee, RedirectAttributes flash) {
        try {
            zones.findById(id).ifPresent(z -> { z.setFee(money(fee)); zones.save(z); });
            flash.addFlashAttribute("ok", "Fee updated.");
        } catch (IllegalArgumentException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/delivery";
    }

    @PostMapping("/zones/{id}/delete")
    public String delete(@PathVariable Long id) {
        zones.deleteById(id);
        return "redirect:/admin/delivery";
    }

    private static BigDecimal money(BigDecimal v) {
        if (v == null || v.signum() < 0 || v.compareTo(MAX) > 0)
            throw new IllegalArgumentException("Enter an amount between 0 and 100000");
        return v.setScale(2, RoundingMode.HALF_UP);
    }
}
