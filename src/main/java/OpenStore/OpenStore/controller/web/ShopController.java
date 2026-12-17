package OpenStore.OpenStore.controller.web;

import OpenStore.OpenStore.dto.*;
import OpenStore.OpenStore.enums.PaymentMethod;
import OpenStore.OpenStore.exception.DuplicateResourceException;
import OpenStore.OpenStore.exception.InsufficientStockException;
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



    // The bag keeps only ids and quantities; prices always come from the database
    @SuppressWarnings("unchecked")
    private Map<Long, Integer> bag(HttpSession session) {
        var bag = (Map<Long, Integer>) session.getAttribute("bag");
        if (bag == null) session.setAttribute("bag", bag = new LinkedHashMap<Long, Integer>());
        return bag;
    }

    private void fill(HttpSession session, Model model) {
        var lines = bag(session).entrySet().stream().map(e -> {
            var v = products.findVariant(e.getKey());
            return new Line(products.findById(v.productId()), v, e.getValue());
        }).toList();
        model.addAttribute("lines", lines);
        model.addAttribute("total", lines.stream().map(Line::total).reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    // The user id comes from the login, never from the URL
    private Long userId(Principal me) { return users.findByEmail(me.getName()).id(); }

    @GetMapping("/cart")
    public String cart(HttpSession session, Model model) {
        fill(session, model);
        return "cart";
    }

    @PostMapping("/cart/add")
    public String add(@RequestParam Long variantId, @RequestParam int quantity, HttpSession session) {
        var v = products.findVariant(variantId);
        int max = Math.min(v.stock(), 999);
        if (products.findById(v.productId()).active() && max > 0) {
            int wanted = bag(session).getOrDefault(variantId, 0) + Math.max(1, quantity);
            bag(session).put(variantId, Math.min(wanted, max));
        }
        return "redirect:/cart";
    }

    @PostMapping("/cart/remove")
    public String remove(@RequestParam Long variantId, HttpSession session) {
        bag(session).remove(variantId);
        return "redirect:/cart";
    }

    @GetMapping("/checkout")
    public String checkout(Principal me, HttpSession session, Model model) {
        if (bag(session).isEmpty()) return "redirect:/cart";
        fill(session, model);
        model.addAttribute("addresses", addresses.findUserAddresses(userId(me)));
        return "checkout";
    }

    @PostMapping("/checkout/address")
    public String saveAddress(@Valid @ModelAttribute AddressDtos.AddressRequest request, BindingResult result,
                              Principal me, RedirectAttributes flash) {
        if (result.hasErrors()) flash.addFlashAttribute("error", result.getAllErrors().get(0).getDefaultMessage());
        else addresses.create(userId(me), request);
        return "redirect:/checkout";
    }

    @PostMapping("/checkout/order")
    public String order(@RequestParam Long addressId, Principal me, HttpSession session, RedirectAttributes flash) {
        if (bag(session).isEmpty()) return "redirect:/cart";
        var items = bag(session).entrySet().stream()
                .map(e -> new OrderDtos.OrderItemRequest(e.getKey(), e.getValue())).toList();
        try {
            orders.createOrder(userId(me),
                    new OrderDtos.CreateOrderRequest(addressId, PaymentMethod.CASH_ON_DELIVERY, items));
        } catch (InsufficientStockException e) {
            flash.addFlashAttribute("error", "An item has less stock than you asked for. Remove it and add it again.");
            return "redirect:/cart";
        }
        bag(session).clear();
        return "redirect:/orders";
    }

    @GetMapping("/orders")
    public String myOrders(Principal me, Model model) {
        model.addAttribute("orders", orders.findUserOrders(userId(me)));
        return "orders";
    }

    @GetMapping("/login")
    public String login(Model model) {
        model.addAttribute("products", products.searchActiveByName(""));
        return "login";
    }

    @GetMapping("/register")
    public String registerForm() { return "register"; }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute UserDtos.RegisterUserRequest request, BindingResult result, Model model) {
        if (result.hasErrors()) {
            model.addAttribute("error", result.getAllErrors().get(0).getDefaultMessage());
            return "register";
        }
        try {
            users.register(request);
        } catch (DuplicateResourceException e) {
            model.addAttribute("error", e.getMessage());
            return "register";
        }
        return "redirect:/login";
    }
}
