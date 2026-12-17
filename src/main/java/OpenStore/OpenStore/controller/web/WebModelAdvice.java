package OpenStore.OpenStore.controller.web;

import OpenStore.OpenStore.dto.CategoryDtos;
import OpenStore.OpenStore.service.CategoryService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.security.Principal;
import java.util.List;
import java.util.Map;

/** Data every page needs for the navbar and footer. */
@ControllerAdvice
@RequiredArgsConstructor
public class WebModelAdvice {

    private final CategoryService categories;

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
    public int bagCount(HttpSession session) {
        var bag = (Map<Long, Integer>) session.getAttribute("bag");
        return bag == null ? 0 : bag.values().stream().mapToInt(Integer::intValue).sum();
    }

    @ModelAttribute("isAdmin")
    public boolean isAdmin(Authentication auth) {
        return auth != null && auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }
}
