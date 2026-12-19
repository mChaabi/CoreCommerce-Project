package OpenStore.OpenStore.service;

import OpenStore.OpenStore.repository.ProductVariantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service("colorDots")
@RequiredArgsConstructor
public class ColorDotService {

    public record Dot(String name, String hex) {}

    private final ProductVariantRepository variants;
    private volatile Map<Long, List<Dot>> cache = Map.of();
    private volatile long loadedAt;

    public List<Dot> of(Long productId) {
        if (System.currentTimeMillis() - loadedAt > 20_000) refresh();
        return cache.getOrDefault(productId, List.of());
    }

    private synchronized void refresh() {
        if (System.currentTimeMillis() - loadedAt <= 20_000) return;
        Map<Long, List<Dot>> map = new HashMap<>();
        for (Object[] r : variants.findInStockColors())
            map.computeIfAbsent((Long) r[0], k -> new ArrayList<>()).add(new Dot((String) r[1], (String) r[2]));
        cache = map;
        loadedAt = System.currentTimeMillis();
    }
}