package OpenStore.OpenStore.service;

import OpenStore.OpenStore.dto.InventoryDtos;
import OpenStore.OpenStore.dto.StockChangedEvent;
import OpenStore.OpenStore.entity.StockMovement;
import OpenStore.OpenStore.exception.InsufficientStockException;
import OpenStore.OpenStore.exception.ResourceNotFoundException;
import OpenStore.OpenStore.repository.ProductVariantRepository;
import OpenStore.OpenStore.repository.StockMovementRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class InventoryService {

    private final ProductVariantRepository variants;
    private final StockMovementRepository movements;
    private final ApplicationEventPublisher events;

    @Transactional(readOnly = true)
    public List<InventoryDtos.Row> rows() {
        return variants.findAllForInventory().stream().map(v -> new InventoryDtos.Row(
                v.getId(), v.getProduct().getId(), v.getProduct().getName(), v.getProduct().getSku(),
                v.getProduct().getCategory().getName(), v.getProduct().getImageUrl(),
                v.getColor(), v.getColorHex(), v.getSize(), v.getStockQty(), v.getProduct().getActive())).toList();
    }

    @Transactional(readOnly = true)
    public List<InventoryDtos.Movement> recent(int limit) {
        var page = PageRequest.of(0, Math.max(1, Math.min(limit, 500)), Sort.by("id").descending());
        return movements.findAll(page).stream().map(m -> new InventoryDtos.Movement(m.getId(), m.getProductName(),
                m.getLabel(), m.getDelta(), m.getStockAfter(), m.getSource(), m.getReason(), m.getCreatedAt())).toList();
    }

    /** +5 = goods received, -1 = one sold. Never goes below zero. */
    @Transactional
    public void adjust(Long variantId, int delta, String source, String reason) {
        if (delta == 0) return;
        int changed = delta > 0 ? variants.incrementStock(variantId, delta) : variants.decrementStockIfAvailable(variantId, -delta);
        if (changed == 0) {
            if (variants.stockOf(variantId).isEmpty()) throw new ResourceNotFoundException("Variant", "id", variantId);
            throw new InsufficientStockException(variantId, -delta);
        }
        record(variantId, delta, source, reason);
    }

    /** A stock count: "there are really 12 on the shelf". */
    @Transactional
    public void set(Long variantId, int stock, String source, String reason) {
        int before = variants.stockOf(variantId).orElseThrow(() -> new ResourceNotFoundException("Variant", "id", variantId));
        if (before == stock) return;
        variants.updateStock(variantId, stock);
        record(variantId, stock - before, source, reason);
    }

    /** Call it in the same transaction, right after the stock changed in the database. */
    @Transactional
    public void record(Long variantId, int delta, String source, String reason) {
        List<Object[]> rows = variants.snapshot(variantId);
        if (rows.isEmpty()) return;
        Object[] r = rows.get(0);
        String size = (String) r[3];
        String label = "One size".equals(size) ? (String) r[2] : r[2] + " / " + size;
        String why = reason == null ? "" : reason.length() > 160 ? reason.substring(0, 160) : reason;
        StockMovement m = movements.save(StockMovement.builder().variantId(variantId).productId((Long) r[0])
                .productName((String) r[1]).label(label).delta(delta).stockAfter((Integer) r[4])
                .source(source).reason(why).build());
        events.publishEvent(new StockChangedEvent(variantId, m.getProductId(), m.getProductName(), m.getLabel(),
                delta, m.getStockAfter(), source));
    }
}
