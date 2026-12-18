package OpenStore.OpenStore.service;

import OpenStore.OpenStore.dto.OrderPlacedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.math.RoundingMode;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final JavaMailSender mailer;

    @Value("${spring.mail.username:}") private String from;
    @Value("${shop.notify-email:}") private String owner;

    // Runs after the order is saved, in the background, so a mail problem can never break an order
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onOrderPlaced(OrderPlacedEvent event) {
        if (from.isBlank()) return;                                   // mail is not set up
        var o = event.order();
        String items = o.items().stream()
                .map(i -> "- " + i.productName() + (i.label().isEmpty() ? "" : " (" + i.label() + ")") + " x " + i.quantity())
                .collect(Collectors.joining("\n"));
        String total = "$" + o.totalAmount().setScale(2, RoundingMode.HALF_UP).toPlainString();

        send(owner, "New order " + o.orderNumber() + " - " + total,
                "Customer: " + o.shippingAddress().fullName() + "\nPhone: " + o.shippingAddress().phone()
                        + "\nCity: " + o.shippingAddress().city() + "\n\n" + items + "\n\nCash to collect: " + total);
        send(o.customerEmail(), "Your Veloura order " + o.orderNumber(),
                "Hello " + o.shippingAddress().fullName() + ",\n\nThank you for your order.\n\n" + items
                        + "\n\nTotal to pay on delivery: " + total
                        + "\n\nYou can follow your order and print your invoice in My orders.\n\nVeloura");
    }

    private void send(String to, String subject, String text) {
        if (to == null || to.isBlank()) return;
        try {
            var message = new SimpleMailMessage();
            message.setFrom(from);
            message.setTo(to);
            message.setSubject(subject);
            message.setText(text);
            mailer.send(message);
        } catch (Exception e) {
            log.warn("Could not send email to {}: {}", to, e.getMessage());
        }
    }
}
