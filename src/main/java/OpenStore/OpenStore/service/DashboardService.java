package OpenStore.OpenStore.service;

import OpenStore.OpenStore.dto.OrderDtos;
import OpenStore.OpenStore.enums.OrderStatus;
import OpenStore.OpenStore.mapper.OrderMapper;
import OpenStore.OpenStore.repository.ContactMessageRepository;
import OpenStore.OpenStore.repository.OrderItemRepository;
import OpenStore.OpenStore.repository.OrderRepository;
import OpenStore.OpenStore.repository.ProductVariantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardService {

    private final OrderRepository orders;
    private final OrderItemRepository items;
    private final ProductVariantRepository variants;
    private final ContactMessageRepository messages;
    private final OrderMapper orderMapper;

    public record Day(LocalDate date, BigDecimal total, long count, int height) {
        public String label() { return date.format(DateTimeFormatter.ofPattern("EEE d MMM", Locale.ENGLISH)); }
        public String day() { return String.valueOf(date.getDayOfMonth()); }
    }
    public record Top(Long productId, String name, String imageUrl, long units, BigDecimal revenue, int share) {}
    public record Low(Long productId, String name, String label, int stock) {}
    public record Overview(BigDecimal todaySales, long todayCount, BigDecimal weekSales, long weekCount, Integer weekChange,
                           BigDecimal fortnightSales, long toConfirm, BigDecimal onTheRoad, long newMessages,
                           List<Day> days, List<Top> best, List<Low> low,
                           List<OrderDtos.OrderResponse> recent, Map<OrderStatus, Long> byStatus) {}

    public Overview overview() {
        LocalDate today = LocalDate.now();

        Map<LocalDate, BigDecimal> sums = new HashMap<>();
        Map<LocalDate, Long> counts = new HashMap<>();
        for (Object[] row : orders.salesSince(today.minusDays(13).atStartOfDay(), OrderStatus.CANCELLED)) {
            LocalDate day = ((LocalDateTime) row[0]).toLocalDate();
            sums.merge(day, (BigDecimal) row[1], BigDecimal::add);
            counts.merge(day, 1L, Long::sum);
        }

        BigDecimal peak = sums.values().stream().filter(v -> v.signum() > 0).max(Comparator.naturalOrder()).orElse(BigDecimal.ONE);
        List<Day> days = new ArrayList<>();
        BigDecimal thisWeek = BigDecimal.ZERO, lastWeek = BigDecimal.ZERO, fortnight = BigDecimal.ZERO;
        long weekCount = 0;
        for (int back = 13; back >= 0; back--) {                        // oldest first, today last
            LocalDate date = today.minusDays(back);
            BigDecimal total = sums.getOrDefault(date, BigDecimal.ZERO);
            long count = counts.getOrDefault(date, 0L);
            int height = total.signum() == 0 ? 0
                    : Math.max(4, total.multiply(BigDecimal.valueOf(100)).divide(peak, 0, RoundingMode.HALF_UP).intValue());
            days.add(new Day(date, total, count, height));
            fortnight = fortnight.add(total);
            if (back <= 6) { thisWeek = thisWeek.add(total); weekCount += count; }
            else lastWeek = lastWeek.add(total);
        }
        Integer change = lastWeek.signum() == 0 ? null
                : thisWeek.subtract(lastWeek).multiply(BigDecimal.valueOf(100)).divide(lastWeek, 0, RoundingMode.HALF_UP).intValue();
        Day now = days.get(days.size() - 1);

        List<Object[]> rows = items.bestSellers(today.minusDays(29).atStartOfDay(), OrderStatus.CANCELLED, PageRequest.of(0, 5));
        long top = rows.isEmpty() ? 1 : Math.max(1, ((Number) rows.get(0)[3]).longValue());
        List<Top> best = rows.stream().map(r -> {
            long units = ((Number) r[3]).longValue();
            return new Top((Long) r[0], (String) r[1], (String) r[2], units, (BigDecimal) r[4], (int) Math.max(6, units * 100 / top));
        }).toList();

        List<Low> low = variants.findLowStock(3, PageRequest.of(0, 8)).stream()
                .map(v -> new Low(v.getProduct().getId(), v.getProduct().getName(),
                        "One size".equals(v.getSize()) ? v.getColor() : v.getColor() + " · " + v.getSize(), v.getStockQty()))
                .toList();

        Map<OrderStatus, Long> byStatus = new EnumMap<>(OrderStatus.class);
        for (OrderStatus s : OrderStatus.values()) byStatus.put(s, orders.countByStatus(s));
        BigDecimal road = orders.sumByStatus(OrderStatus.SHIPPED);

        return new Overview(now.total(), now.count(), thisWeek, weekCount, change, fortnight,
                byStatus.get(OrderStatus.PENDING), road == null ? BigDecimal.ZERO : road,
                messages.countByAnswered(false), days, best, low,
                orders.findTop6ByOrderByCreatedAtDesc().stream().map(orderMapper::toResponse).toList(), byStatus);
    }
}
