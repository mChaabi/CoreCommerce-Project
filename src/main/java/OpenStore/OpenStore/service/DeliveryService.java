package OpenStore.OpenStore.service;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.Normalizer;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

@Component
@ConfigurationProperties(prefix = "shop.delivery")
@Getter
@Setter
public class DeliveryService {

    private BigDecimal freeFrom = new BigDecimal("100");
    private BigDecimal defaultFee = new BigDecimal("5");
    private Map<String, BigDecimal> fees = new HashMap<>();

    public BigDecimal feeFor(String city, BigDecimal subtotal) {
        if (freeFrom.signum() > 0 && subtotal.compareTo(freeFrom) >= 0) return BigDecimal.ZERO;
        return fees.getOrDefault(key(city), defaultFee);
    }

    public BigDecimal remainingForFree(BigDecimal subtotal) {
        return freeFrom.signum() <= 0 ? BigDecimal.ZERO : freeFrom.subtract(subtotal).max(BigDecimal.ZERO);
    }

    public int progress(BigDecimal subtotal) {
        if (freeFrom.signum() <= 0) return 100;
        return subtotal.multiply(BigDecimal.valueOf(100)).divide(freeFrom, 0, RoundingMode.DOWN)
                .min(BigDecimal.valueOf(100)).intValue();
    }

    // "Tétouan" -> "tetouan", "Casa Blanca" -> "casablanca"
    private static String key(String city) {
        if (city == null) return "";
        return Normalizer.normalize(city, Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT).replaceAll("[^a-z]", "");
    }
}