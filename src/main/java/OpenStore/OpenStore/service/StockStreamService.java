package OpenStore.OpenStore.service;

import OpenStore.OpenStore.dto.StockChangedEvent;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
public class StockStreamService {

    private final List<SseEmitter> clients = new CopyOnWriteArrayList<>();

    public SseEmitter subscribe() {
        SseEmitter emitter = new SseEmitter(0L);                       // no timeout
        clients.add(emitter);
        emitter.onCompletion(() -> clients.remove(emitter));
        emitter.onTimeout(() -> clients.remove(emitter));
        emitter.onError(e -> clients.remove(emitter));
        send(emitter, "hello", "ok");
        return emitter;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void on(StockChangedEvent e) {
        Map<String, Object> data = Map.of("variantId", e.variantId(), "productId", e.productId(), "product", e.product(),
                "label", e.label(), "delta", e.delta(), "stock", e.stock(), "source", e.source());
        clients.forEach(c -> send(c, "stock", data));
    }

    @Scheduled(fixedRate = 25_000)                                     // keeps the connection alive
    public void ping() { clients.forEach(c -> send(c, "ping", "1")); }

    private void send(SseEmitter client, String name, Object data) {
        try { client.send(SseEmitter.event().name(name).data(data)); }
        catch (Exception e) { clients.remove(client); }
    }
}
