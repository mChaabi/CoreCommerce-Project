package OpenStore.OpenStore.controller.web;

import OpenStore.OpenStore.dto.*;
import OpenStore.OpenStore.enums.PaymentMethod;
import OpenStore.OpenStore.exception.DuplicateResourceException;
import OpenStore.OpenStore.exception.InsufficientStockException;
import OpenStore.OpenStore.exception.InvalidOrderStateException;
import OpenStore.OpenStore.exception.ResourceNotFoundException;
import OpenStore.OpenStore.service.*;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.security.Principal;
import java.util.*;

@Controller
@RequiredArgsConstructor
public class ShopController {

    private final ProductService products;
    private final OrderService orders;
    private final AddressService addresses;
    private final UserService users;
    private final DeliveryService delivery;
    private final MessageSource messages;

    public record Line(ProductDtos.ProductResponse p, ProductDtos.VariantResponse v, int qty) {
        public BigDecimal total() { return p.price().multiply(BigDecimal.valueOf(qty)); }
    }

    @PostMapping("/checkout/address")
    public String saveAddress(@Valid @ModelAttribute AddressDtos.AddressRequest request, BindingResult result,
                              @RequestParam(required = false) String now, Principal me, Locale locale, RedirectAttributes flash) {
        if (result.hasErrors()) flash.addFlashAttribute("error", messages.getMessage("addr.err", null, locale));
        else addresses.create(userId(me), request);
        return "redirect:/checkout" + (now != null ? "?now=1" : "");
    }

    @PostMapping("/checkout/order")
    public String order(@RequestParam Long addressId, @RequestParam(required = false) String now,
                        Principal me, HttpSession session, Locale locale, RedirectAttributes flash) {
        var cart = items(session, now != null);
        if (cart.isEmpty()) return "redirect:/cart";
        var lines = cart.entrySet().stream()
                .map(e -> new OrderDtos.OrderItemRequest(e.getKey(), e.getValue())).toList();
        try {
            var placed = orders.createOrder(userId(me),
                    new OrderDtos.CreateOrderRequest(addressId, PaymentMethod.CASH_ON_DELIVERY, lines));
            flash.addFlashAttribute("sent", messages.getMessage("msg.orderConfirmed", new Object[]{placed.orderNumber()}, locale));
        } catch (InsufficientStockException e) {
            flash.addFlashAttribute("sent", messages.getMessage("msg.soldOutNow", null, locale));
            return "redirect:/";
        }
        cart.clear();
        return "redirect:/orders";
    }

    @PostMapping("/orders/{id}/cancel")
    public String cancel(@PathVariable Long id, Principal me, Locale locale, RedirectAttributes flash) {
        try {
            orders.cancelOwnOrder(userId(me), id);
            flash.addFlashAttribute("sent", messages.getMessage("msg.orderCancelled", null, locale));
        } catch (InvalidOrderStateException e) {
            flash.addFlashAttribute("sent", messages.getMessage("msg.cancelOnlyPending", null, locale));
        }
        return "redirect:/orders";
    }


    // "bag" = normal shopping bag, "now" = a single item the customer is ordering right away
    @SuppressWarnings("unchecked")
    private Map<Long, Integer> items(HttpSession session, boolean now) {
        String key = now ? "now" : "bag";
        var items = (Map<Long, Integer>) session.getAttribute(key);
        if (items == null) session.setAttribute(key, items = new LinkedHashMap<Long, Integer>());
        return items;
    }

    private Long userId(Principal me) {
        if (me == null || me.getName() == null || me.getName().isBlank()) {
            throw new IllegalStateException("Authenticated user not found");
        }
        return users.findByEmail(me.getName()).id();
    }

    private Map<Long, Integer> bag(HttpSession session) { return items(session, false); }

    private BigDecimal fill(HttpSession session, Model model, boolean now) {
        var lines = new ArrayList<Line>();
        for (var it = items(session, now).entrySet().iterator(); it.hasNext(); ) {
            var entry = it.next();
            try {
                var variant = products.findVariant(entry.getKey());
                lines.add(new Line(products.findById(variant.productId()), variant, entry.getValue()));
            } catch (ResourceNotFoundException e) {
                it.remove();                    // the size or product no longer exists
            }
        }
        model.addAttribute("lines", lines);
        BigDecimal subtotal = lines.stream().map(Line::total).reduce(BigDecimal.ZERO, BigDecimal::add);
        model.addAttribute("total", subtotal);
        model.addAttribute("freeFrom", delivery.getFreeFrom());
        model.addAttribute("remaining", delivery.remainingForFree(subtotal));
        model.addAttribute("progress", delivery.progress(subtotal));
        return subtotal;
    }

    // Called by JavaScript: send back only the bag panel. A normal form post still redirects.
    private String reply(HttpSession session, Model model, String ajax) {
        if (ajax == null) return "redirect:/cart";
        fill(session, model, false);
        return "fragments/minibag :: content";
    }

    @GetMapping("/cart")
    public String cart(HttpSession session, Model model) {
        fill(session, model, false);
        return "cart";
    }

    @GetMapping("/cart/mini")
    public String mini(HttpSession session, Model model) {
        fill(session, model, false);
        return "fragments/minibag :: content";
    }

    @PostMapping("/cart/add")
    public String add(@RequestParam Long variantId, @RequestParam int quantity, HttpSession session, Model model,
                      @RequestHeader(value = "X-Requested-With", required = false) String ajax) {
        var v = products.findVariant(variantId);
        int max = Math.min(v.stock(), 99);
        if (products.findById(v.productId()).active() && max > 0) {
            int wanted = bag(session).getOrDefault(variantId, 0) + Math.max(1, quantity);
            bag(session).put(variantId, Math.min(wanted, max));
        }
        return reply(session, model, ajax);
    }

    @PostMapping("/cart/update")
    public String update(@RequestParam Long variantId, @RequestParam int quantity, HttpSession session, Model model,
                         @RequestHeader(value = "X-Requested-With", required = false) String ajax) {
        var bag = bag(session);
        if (bag.containsKey(variantId)) {
            int max = Math.min(products.findVariant(variantId).stock(), 99);
            if (quantity <= 0 || max <= 0) bag.remove(variantId);
            else bag.put(variantId, Math.min(quantity, max));
        }
        return reply(session, model, ajax);
    }

    @PostMapping("/cart/remove")
    public String remove(@RequestParam Long variantId, HttpSession session, Model model,
                         @RequestHeader(value = "X-Requested-With", required = false) String ajax) {
        bag(session).remove(variantId);
        return reply(session, model, ajax);
    }

    private static final List<String> STEPS = List.of("Received", "Confirmed", "Shipped", "Delivered");

    @GetMapping("/orders")
    public String myOrders(Principal me, Model model) {
        model.addAttribute("orders", orders.findUserOrders(userId(me)));
        model.addAttribute("steps", STEPS);
        return "orders";
    }

    @PostMapping("/orders/{id}/cancel")
    public String cancel(@PathVariable Long id, Principal me, RedirectAttributes flash) {
        try {
            orders.cancelOwnOrder(userId(me), id);
            flash.addFlashAttribute("sent", "Your order was cancelled.");
        } catch (InvalidOrderStateException e) {
            flash.addFlashAttribute("sent", e.getMessage());
        }
        return "redirect:/orders";
    }

    @PostMapping("/checkout/now")
    public String orderNow(@RequestParam Long variantId, @RequestParam int quantity, HttpSession session) {
        var variant = products.findVariant(variantId);
        if (variant.stock() <= 0 || !products.findById(variant.productId()).active()) {
            return "redirect:/products/" + variant.productId();
        }
        var now = items(session, true);
        now.clear();
        now.put(variantId, Math.max(1, Math.min(quantity, Math.min(variant.stock(), 99))));
        return "redirect:/checkout?now=1";
    }

    @GetMapping("/checkout")
    public String checkout(@RequestParam(required = false) String now, Principal me,
                           HttpSession session, Model model) {
        boolean isNow = now != null;
        if (items(session, isNow).isEmpty()) return "redirect:/cart";
        fill(session, model, isNow);
        model.addAttribute("now", isNow);
        model.addAttribute("addresses", addresses.findUserAddresses(userId(me)));
        return "checkout";
    }

    @PostMapping("/checkout/address")
    public String saveAddress(@Valid @ModelAttribute AddressDtos.AddressRequest request, BindingResult result,
                              @RequestParam(required = false) String now, Principal me, RedirectAttributes flash) {
        if (result.hasErrors()) flash.addFlashAttribute("error", result.getAllErrors().get(0).getDefaultMessage());
        else addresses.create(userId(me), request);
        return "redirect:/checkout" + (now != null ? "?now=1" : "");
    }

    @PostMapping("/checkout/order")
    public String order(@RequestParam Long addressId, @RequestParam(required = false) String now,
                        Principal me, HttpSession session, RedirectAttributes flash) {
        var cart = items(session, now != null);
        if (cart.isEmpty()) return "redirect:/cart";
        var lines = cart.entrySet().stream()
                .map(e -> new OrderDtos.OrderItemRequest(e.getKey(), e.getValue())).toList();
        try {
            var placed = orders.createOrder(userId(me),
                    new OrderDtos.CreateOrderRequest(addressId, PaymentMethod.CASH_ON_DELIVERY, lines));
            flash.addFlashAttribute("sent", "Order " + placed.orderNumber() + " confirmed. Pay on delivery.");
        } catch (InsufficientStockException e) {
            flash.addFlashAttribute("sent", "That size or colour just sold out. Please choose another.");
            return "redirect:/";
        }
        cart.clear();
        return "redirect:/orders";
    }}