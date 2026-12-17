package OpenStore.OpenStore.config;

import OpenStore.OpenStore.repository.UserRepository;
import OpenStore.OpenStore.service.WishlistService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class LoginSuccessHandler extends SavedRequestAwareAuthenticationSuccessHandler {

    private final WishlistService wishlist;
    private final UserRepository users;

    @Override
    @SuppressWarnings("unchecked")
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication auth) throws IOException, ServletException {
        HttpSession session = request.getSession(false);
        Set<Long> saved = session == null ? null : (Set<Long>) session.getAttribute("wish");
        if (saved != null && !saved.isEmpty()) {
            users.findByEmailIgnoreCase(auth.getName()).ifPresent(u -> wishlist.merge(u.getId(), saved));
            session.removeAttribute("wish");
        }
        super.onAuthenticationSuccess(request, response, auth);
    }
}