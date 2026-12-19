package OpenStore.OpenStore.service;

import OpenStore.OpenStore.entity.Setting;
import OpenStore.OpenStore.repository.SettingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class SettingsService {

    public record Theme(String id, String label, String brand, String gold, String bg, String soft, String ink) {}
    public record Banner(String text, String link) {}
    public record About(String title, String text, String image) {}

    public static final List<Theme> THEMES = List.of(
            new Theme("noir", "Black and gold", "#111111", "#c9a24b", "#f7f5f0", "#e8e4da", "#141414"),
            new Theme("emerald", "Emerald", "#0f4c3a", "#c9a24b", "#f4f7f4", "#dbe9e0", "#10261e"),
            new Theme("mocha", "Mocha", "#4a2f27", "#d08c60", "#faf5f0", "#ecdcd0", "#2a1a14"),
            new Theme("navy", "Navy", "#1d2c5a", "#e0b84c", "#f3f5fa", "#dfe4f1", "#121a38"),
            new Theme("olive", "Olive", "#3d4a1f", "#c9a24b", "#f6f6ee", "#e3e6d0", "#1d2410") );


    private final SettingRepository repo;
    @Value("${shop.whatsapp:}") private String defaultWhatsapp;
    @Value("${shop.return-days:3}") private String defaultReturnDays;
    private volatile Map<String, String> cache;

    private Map<String, String> defaults() {
        Map<String, String> d = new HashMap<>();
        d.put("theme", "noir");
        d.put("freeFrom", "100");            // set your real values in the admin
        d.put("defaultFee", "5");
        d.put("announcement", "");
        d.put("announcementLink", "");
        d.put("aboutTitle", "About Veloura");
        d.put("aboutText", "Veloura is a women's boutique for bags, boots and sneakers.");
        d.put("aboutImage", "");
        d.put("whatsapp", defaultWhatsapp);
        d.put("returnDays", defaultReturnDays);
        return d;
    }

    private Map<String, String> values() {
        Map<String, String> current = cache;
        if (current == null) {
            Map<String, String> loaded = defaults();
            repo.findAll().forEach(s -> loaded.put(s.getKey(), s.getValue() == null ? "" : s.getValue()));
            cache = current = loaded;
        }
        return current;
    }

    public String get(String key) { return values().getOrDefault(key, ""); }
    public Map<String, String> all() { return Map.copyOf(values()); }

    public BigDecimal decimal(String key) {
        try { return new BigDecimal(get(key)); } catch (NumberFormatException e) { return new BigDecimal(defaults().get(key)); }
    }

    public int integer(String key) {
        try { return Integer.parseInt(get(key)); } catch (NumberFormatException e) { return Integer.parseInt(defaults().get(key)); }
    }

    public Theme theme() {
        String id = get("theme");
        return THEMES.stream().filter(t -> t.id().equals(id)).findFirst().orElse(THEMES.get(0));
    }

    // Built only from the fixed list above, so it can never contain visitor input
    public String themeCss() {
        Theme t = theme();
        return ":root{--brand:%s;--gold:%s;--bg:%s;--soft:%s;--ink:%s;--shadow:0 18px 40px color-mix(in srgb,%s 14%%,transparent)}"
                .formatted(t.brand(), t.gold(), t.bg(), t.soft(), t.ink(), t.brand());
    }

    public Banner banner(String lang) {
        String text = localized("announcement", lang);
        return text.isBlank() ? null : new Banner(text, get("announcementLink"));
    }

    public About about(String lang) {
        String image = get("aboutImage");
        return new About(localized("aboutTitle", lang), localized("aboutText", lang), image.isBlank() ? null : image);
    }

    private String localized(String key, String lang) {
        String value = "en".equals(lang) ? "" : get(key + "_" + lang);
        return value.isBlank() ? get(key) : value;
    }

    @Transactional
    public void save(Map<String, String> changes) {
        changes.forEach((k, v) -> repo.save(new Setting(k, v)));
        cache = null;
    }
}
