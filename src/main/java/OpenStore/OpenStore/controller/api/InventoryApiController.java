package OpenStore.OpenStore.controller.api;


import OpenStore.OpenStore.dto.InventoryDtos;
import OpenStore.OpenStore.service.InventoryService;
import OpenStore.OpenStore.service.StockStreamService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class InventoryApiController {
    private final InventoryService inventory;
    private final StockStreamService stream;
    @GetMapping("/whoami")                       // lets the app check the login
    public Map<String, Object> whoami(Authentication auth) { return Map.of("email", auth.getName()); }

    @GetMapping("/inventory")
    public List<InventoryDtos.Row> list() { return inventory.rows(); }

    @PostMapping("/variants/{id}/adjust")
    public ResponseEntity<Void> adjust(@PathVariable Long id, @Valid @RequestBody InventoryDtos.AdjustRequest r) {
        inventory.adjust(id, r.delta(), "DESKTOP", r.reason());
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/variants/{id}/stock")
    public ResponseEntity<Void> set(@PathVariable Long id, @Valid @RequestBody InventoryDtos.SetRequest r) {
        inventory.set(id, r.stock(), "DESKTOP", r.reason());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/stock/movements")
    public List<InventoryDtos.Movement> movements(@RequestParam(defaultValue = "100") int limit) {
        return inventory.recent(limit);
    }}
