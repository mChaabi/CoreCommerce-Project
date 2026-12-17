package OpenStore.OpenStore.service;

import OpenStore.OpenStore.dto.ProductDtos;
import OpenStore.OpenStore.entity.Product;
import OpenStore.OpenStore.entity.WishlistItem;
import OpenStore.OpenStore.exception.ResourceNotFoundException;
import OpenStore.OpenStore.mapper.ProductMapper;
import OpenStore.OpenStore.repository.ProductRepository;
import OpenStore.OpenStore.repository.UserRepository;
import OpenStore.OpenStore.repository.WishlistRepository;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.Principal;
import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WishlistService {

    private static final int MAX = 200;

    private final WishlistRepository wishlist;
    private final ProductRepository products;
    private final UserRepository users;
    private final ProductMapper mapper;

    public Set<Long> ids(Principal me, HttpSession session) {
        return me == null ? new HashSet<>(sessionSet(session, false)) : wishlist.findProductIds(userId(me));
    }

    public List<ProductDtos.ProductResponse> list(Principal me, HttpSession session) {
        List<Product> found = me == null
                ? products.findAllById(sessionSet(session, false)).stream().filter(Product::getActive).toList()
                : wishlist.findProducts(userId(me));
        return found.stream().map(mapper::toResponse).toList();
    }

    /** Returns true when the product is now saved, false when it was removed. */
    @Transactional
    public boolean toggle(Principal me, HttpSession session, Long productId) {
        Product product = products.findById(productId).filter(Product::getActive)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", productId));

        if (me == null) {
            Set<Long> saved = sessionSet(session, true);
            if (saved.remove(productId)) return false;
            if (saved.size() >= MAX) return false;
            saved.add(productId);
            return true;
        }
        Long userId = userId(me);
        if (wishlist.deleteByUserAndProduct(userId, productId) > 0) return false;
        if (wishlist.countByUser_Id(userId) >= MAX) return false;
        wishlist.save(WishlistItem.builder().user(users.getReferenceById(userId)).product(product).build());
        return true;
    }

    /** After login: move what the visitor saved into their account. */
    @Transactional
    public void merge(Long userId, Set<Long> productIds) {
        Set<Long> have = wishlist.findProductIds(userId);
        long room = MAX - have.size();
        for (Long id : productIds) {
            if (room <= 0) break;
            if (have.contains(id)) continue;
            Optional<Product> product = products.findById(id).filter(Product::getActive);
            if (product.isPresent()) {
                wishlist.save(WishlistItem.builder().user(users.getReferenceById(userId)).product(product.get()).build());
                room--;
            }
        }
    }

    private Long userId(Principal me) {
        return users.findByEmailIgnoreCase(me.getName())
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", me.getName())).getId();
    }

    @SuppressWarnings("unchecked")
    private Set<Long> sessionSet(HttpSession session, boolean create) {
        if (session == null) return new LinkedHashSet<>();
        var saved = (Set<Long>) session.getAttribute("wish");
        if (saved == null) {
            saved = new LinkedHashSet<>();
            if (create) session.setAttribute("wish", saved);
        }
        return saved;
    }
}
