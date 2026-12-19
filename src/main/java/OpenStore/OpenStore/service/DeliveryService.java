package OpenStore.OpenStore.service;

import OpenStore.OpenStore.entity.DeliveryZone;
import OpenStore.OpenStore.repository.DeliveryZoneRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.Normalizer;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DeliveryService {

    private final DeliveryZoneRepository zones;
    private final SettingsService settings;

    public BigDecimal getFreeFrom() { return settings.decimal("freeFrom"); }
    public BigDecimal getDefaultFee() { return settings.decimal("defaultFee"); }

    public BigDecimal feeFor(String city, BigDecimal subtotal) {
        BigDecimal freeFrom = getFreeFrom();
        if (freeFrom.signum() > 0 && subtotal.compareTo(freeFrom) >= 0) return BigDecimal.ZERO;
        return zones.findByCityKey(key(city)).map(DeliveryZone::getFee).orElse(getDefaultFee());
    }

    public BigDecimal remainingForFree(BigDecimal subtotal) {
        BigDecimal freeFrom = getFreeFrom();
        return freeFrom.signum() <= 0 ? BigDecimal.ZERO : freeFrom.subtract(subtotal).max(BigDecimal.ZERO);
    }

    public int progress(BigDecimal subtotal) {
        BigDecimal freeFrom = getFreeFrom();
        if (freeFrom.signum() <= 0) return 100;
        return subtotal.multiply(BigDecimal.valueOf(100)).divide(freeFrom, 0, RoundingMode.DOWN)
                .min(BigDecimal.valueOf(100)).intValue();
    }

    // "Tétouan" -> "tetouan", "Casa Blanca" -> "casablanca"
    public static String key(String city) {
        if (city == null) return "";
        return Normalizer.normalize(city, Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT).replaceAll("[^a-z]", "");
    }
}