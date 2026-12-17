package OpenStore.OpenStore.controller.web;

import OpenStore.OpenStore.service.WishlistService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import java.security.Principal;

@Controller
@RequiredArgsConstructor
public class WishlistController {

    private final WishlistService wishlist;

    public record Toggled(boolean liked, int count) {}

    @GetMapping("/wishlist")
    public String page(Principal me, HttpServletRequest request, Model model) {
        model.addAttribute("items", wishlist.list(me, request.getSession(false)));
        return "wishlist";
    }

    @PostMapping("/wishlist/toggle")
    @ResponseBody
    public Toggled toggle(@RequestParam Long productId, Principal me, HttpSession session) {
        boolean liked;
        try {
            liked = wishlist.toggle(me, session, productId);
        } catch (DataIntegrityViolationException e) {
            liked = true;                    // a double click already saved it
        }
        return new Toggled(liked, wishlist.ids(me, session).size());
    }
}