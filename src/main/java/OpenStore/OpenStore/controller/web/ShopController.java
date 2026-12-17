package OpenStore.OpenStore.controller.web;

import OpenStore.OpenStore.dto.*;
import OpenStore.OpenStore.enums.PaymentMethod;
import OpenStore.OpenStore.exception.DuplicateResourceException;
import OpenStore.OpenStore.exception.InsufficientStockException;
import OpenStore.OpenStore.exception.InvalidOrderStateException;
import OpenStore.OpenStore.service.*;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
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

    public record Line(ProductDtos.ProductResponse p, ProductDtos.VariantResponse v, int qty) {
        public BigDecimal total() { return p.price().multiply(BigDecimal.valueOf(qty)); }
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

    private void fill(HttpSession session, Model model, boolean now) {
        var lines = items(session, now).entrySet().stream().map(e -> {
            var v = products.findVariant(e.getKey());
            return new Line(products.findById(v.productId()), v, e.getValue());
        }).toList();
        model.addAttribute("lines", lines);
        model.addAttribute("total", lines.stream().map(Line::total).reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    @GetMapping("/cart")
    public String cart(HttpSession session, Model model) {
        fill(session, model, false);
        return "cart";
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