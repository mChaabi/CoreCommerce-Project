package OpenStore.OpenStore.controller.web;

import OpenStore.OpenStore.enums.OrderStatus;
import OpenStore.OpenStore.exception.InvalidOrderStateException;
import OpenStore.OpenStore.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/admin/orders")
@RequiredArgsConstructor
public class AdminOrderController {

    private final OrderService orders;

    @GetMapping
    public String list(@RequestParam(required = false) OrderStatus status, Model model) {
        model.addAttribute("orders", orders.findAllForAdmin(status));
        model.addAttribute("counts", orders.countByStatus());
        model.addAttribute("statuses", OrderStatus.values());
        model.addAttribute("selected", status);
        return "admin/orders";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        var order = orders.findForAdmin(id);
        model.addAttribute("order", order);
        model.addAttribute("nextStatuses", order.status().next());
        return "admin/order-detail";
    }

    @PostMapping("/{id}/status")
    public String move(@PathVariable Long id, @RequestParam OrderStatus status, RedirectAttributes flash) {
        try {
            orders.updateStatus(id, status);
            flash.addFlashAttribute("ok", "Order is now " + status + ".");
        } catch (InvalidOrderStateException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/orders/" + id;
    }

    @GetMapping("/{id}/slip")
    public String slip(@PathVariable Long id, Model model) {
        model.addAttribute("orders", List.of(orders.findForAdmin(id)));
        return "admin/slips";
    }

    @GetMapping("/slips")
    public String slips(@RequestParam(defaultValue = "CONFIRMED") OrderStatus status, Model model) {
        model.addAttribute("orders", orders.findAllForAdmin(status));
        return "admin/slips";
    }
}
