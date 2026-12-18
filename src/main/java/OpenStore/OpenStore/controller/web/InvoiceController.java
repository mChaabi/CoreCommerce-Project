package OpenStore.OpenStore.controller.web;

import OpenStore.OpenStore.dto.OrderDtos;
import OpenStore.OpenStore.enums.OrderStatus;
import OpenStore.OpenStore.enums.PaymentStatus;
import OpenStore.OpenStore.service.OrderService;
import OpenStore.OpenStore.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.Principal;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

@Controller
@RequiredArgsConstructor
public class InvoiceController {

    private final OrderService orders;
    private final UserService users;

    @Value("${shop.company.name:Veloura}") private String name;
    @Value("${shop.company.address:}") private String address;
    @Value("${shop.company.phone:}") private String phone;
    @Value("${shop.company.email:}") private String email;
    @Value("${shop.company.tax-id:}") private String taxId;
    @Value("${shop.invoice.vat-rate:0}") private BigDecimal vatRate;

    public record Company(String name, String address, String phone, String email, String taxId) {}
    public record Stamp(String text, String css) {}

    @GetMapping("/orders/{id}/invoice")
    public String mine(@PathVariable Long id, Principal me, Model model) {
        Long userId = users.findByEmail(me.getName()).id();
        return show(orders.findUserOrderDetails(userId, id), "/orders", model);
    }

    @GetMapping("/admin/orders/{id}/invoice")
    public String admin(@PathVariable Long id, Model model) {
        return show(orders.findForAdmin(id), "/admin/orders/" + id, model);
    }

    private String show(OrderDtos.OrderResponse order, String back, Model model) {
        BigDecimal vat = vatRate.signum() <= 0 ? BigDecimal.ZERO
                : order.totalAmount().multiply(vatRate).divide(BigDecimal.ONE.add(vatRate), 2, RoundingMode.HALF_UP);
        model.addAttribute("order", order);
        model.addAttribute("number", "F-" + order.createdAt().getYear() + "-" + String.format("%06d", order.id()));
        model.addAttribute("date", order.createdAt().format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH)));
        model.addAttribute("company", new Company(name, address, phone, email, taxId));
        model.addAttribute("vat", vat);
        model.addAttribute("vatPercent", vatRate.multiply(BigDecimal.valueOf(100)).stripTrailingZeros().toPlainString());
        model.addAttribute("stamp", stamp(order));
        model.addAttribute("back", back);
        return "invoice";
    }

    private static Stamp stamp(OrderDtos.OrderResponse o) {
        if (o.status() == OrderStatus.CANCELLED) return new Stamp("CANCELLED", "cancelled");
        if (o.payment() != null && o.payment().status() == PaymentStatus.COMPLETED) return new Stamp("PAID", "paid");
        return new Stamp("PAY ON DELIVERY", "due");
    }
}
