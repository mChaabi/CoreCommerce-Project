package OpenStore.OpenStore.controller.web;

import OpenStore.OpenStore.dto.OrderDtos;
import OpenStore.OpenStore.enums.OrderStatus;
import OpenStore.OpenStore.enums.PaymentStatus;
import OpenStore.OpenStore.service.InvoicePdfService;
import OpenStore.OpenStore.service.OrderService;
import OpenStore.OpenStore.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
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
    private final InvoicePdfService pdfs;

    @Value("${shop.company.name:Veloura}") private String name;
    @Value("${shop.company.address:}") private String address;
    @Value("${shop.company.phone:}") private String phone;
    @Value("${shop.company.email:}") private String email;
    @Value("${shop.company.tax-id:}") private String taxId;
    @Value("${shop.invoice.vat-rate:0}") private BigDecimal vatRate;
    @Value("${shop.currency:$}") private String currency;

    public record Company(String name, String address, String phone, String email, String taxId) {}
    public record Stamp(String text, String css) {}
    public record Invoice(OrderDtos.OrderResponse order, String number, String date, Company company,
                          BigDecimal vat, String vatPercent, Stamp stamp, String currency) {}

    @GetMapping("/orders/{id}/invoice")
    public String mine(@PathVariable Long id, Principal me, Model model) {
        return show(mineOrder(id, me), "/orders", "/orders/" + id + "/invoice/pdf", model);
    }

    @GetMapping("/orders/{id}/invoice/pdf")
    public ResponseEntity<byte[]> minePdf(@PathVariable Long id, Principal me) {
        return pdf(build(mineOrder(id, me)));
    }

    @GetMapping("/admin/orders/{id}/invoice")
    public String admin(@PathVariable Long id, Model model) {
        return show(orders.findForAdmin(id), "/admin/orders/" + id, "/admin/orders/" + id + "/invoice/pdf", model);
    }

    @GetMapping("/admin/orders/{id}/invoice/pdf")
    public ResponseEntity<byte[]> adminPdf(@PathVariable Long id) {
        return pdf(build(orders.findForAdmin(id)));
    }

    private OrderDtos.OrderResponse mineOrder(Long id, Principal me) {
        return orders.findUserOrderDetails(users.findByEmail(me.getName()).id(), id);   // only your own orders
    }

    private String show(OrderDtos.OrderResponse order, String back, String pdf, Model model) {
        Invoice inv = build(order);
        model.addAttribute("order", order);
        model.addAttribute("number", inv.number());
        model.addAttribute("date", inv.date());
        model.addAttribute("company", inv.company());
        model.addAttribute("vat", inv.vat());
        model.addAttribute("vatPercent", inv.vatPercent());
        model.addAttribute("stamp", inv.stamp());
        model.addAttribute("back", back);
        model.addAttribute("pdf", pdf);
        return "invoice";
    }

    private ResponseEntity<byte[]> pdf(Invoice inv) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(inv.number() + ".pdf").build().toString())
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdfs.render(inv));
    }

    private Invoice build(OrderDtos.OrderResponse order) {
        BigDecimal vat = vatRate.signum() <= 0 ? BigDecimal.ZERO
                : order.totalAmount().multiply(vatRate).divide(BigDecimal.ONE.add(vatRate), 2, RoundingMode.HALF_UP);
        Stamp stamp = order.status() == OrderStatus.CANCELLED ? new Stamp("CANCELLED", "cancelled")
                : order.payment() != null && order.payment().status() == PaymentStatus.COMPLETED ? new Stamp("PAID", "paid")
                : new Stamp("PAY ON DELIVERY", "due");
        return new Invoice(order, "F-" + order.createdAt().getYear() + "-" + String.format("%06d", order.id()),
                order.createdAt().format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH)),
                new Company(name, address, phone, email, taxId), vat,
                vatRate.multiply(BigDecimal.valueOf(100)).stripTrailingZeros().toPlainString(), stamp, currency);
    }
}