package OpenStore.OpenStore.controller.web;

import OpenStore.OpenStore.dto.CategoryDtos;
import OpenStore.OpenStore.enums.OrderStatus;
import OpenStore.OpenStore.repository.ContactMessageRepository;
import OpenStore.OpenStore.repository.OrderRepository;
import OpenStore.OpenStore.service.CategoryService;
import OpenStore.OpenStore.service.SettingsService;
import OpenStore.OpenStore.service.WishlistService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.security.Principal;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Data every page needs for the navbar and footer. */
@ControllerAdvice
@RequiredArgsConstructor
public class WebModelAdvice {

    private final CategoryService categories;
    private final OrderRepository orderRepository;
    private final WishlistService wishlist;
    private final ContactMessageRepository contactMessages;
    private final SettingsService settings;

    @ModelAttribute("whatsapp") public String whatsapp() { return settings.get("whatsapp"); }
    @ModelAttribute("returnDays") public int returnDays() { return settings.integer("returnDays"); }
    @ModelAttribute("themeCss") public String themeCss() { return settings.themeCss(); }
    @ModelAttribute("banner") public SettingsService.Banner banner(Locale locale) { return settings.banner(locale.getLanguage()); }
    @ModelAttribute("about") public SettingsService.About about(Locale locale) { return settings.about(locale.getLanguage()); }

    @ModelAttribute("navCategories")
    public List<CategoryDtos.CategoryResponse> navCategories() {
        return categories.findAll();
    }

    @ModelAttribute("loggedIn")
    public boolean loggedIn(Principal me) {
        return me != null;
    }

    @SuppressWarnings("unchecked")
    @ModelAttribute("bagCount")
    public int bagCount(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        var bag = session == null ? null : (Map<Long, Integer>) session.getAttribute("bag");
        return bag == null ? 0 : bag.values().stream().mapToInt(Integer::intValue).sum();
    }

    @ModelAttribute("newMessages")
    public long newMessages(Authentication auth) {
        boolean admin = auth != null && auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        return admin ? contactMessages.countByAnswered(false) : 0;
    }

    @Value("${shop.base-url}") private String baseUrl;

    @ModelAttribute("baseUrl")
    public String baseUrl() { return baseUrl; }

    @ModelAttribute("isAdmin")
    public boolean isAdmin(Authentication auth) {
        return auth != null && auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }

    @ModelAttribute("wishIds")
    public Set<Long> wishIds(Principal me, HttpServletRequest request) {
        return wishlist.ids(me, request.getSession(false));
    }

    @ModelAttribute("pendingOrders")
    public long pendingOrders(Authentication auth) {
        boolean admin = auth != null && auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        return admin ? orderRepository.countByStatus(OrderStatus.PENDING) : 0;
    }
}