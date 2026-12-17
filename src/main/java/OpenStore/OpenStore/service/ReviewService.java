package OpenStore.OpenStore.service;

import OpenStore.OpenStore.entity.Review;
import OpenStore.OpenStore.entity.User;
import OpenStore.OpenStore.enums.OrderStatus;
import OpenStore.OpenStore.exception.ResourceNotFoundException;
import OpenStore.OpenStore.repository.OrderItemRepository;
import OpenStore.OpenStore.repository.ProductRepository;
import OpenStore.OpenStore.repository.ReviewRepository;
import OpenStore.OpenStore.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.Principal;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReviewService {

    private final ReviewRepository reviews;
    private final OrderItemRepository orderItems;
    private final UserRepository users;
    private final ProductRepository products;

    public record ReviewView(Long id, int rating, String comment, String author, LocalDate date) {}
    public record Summary(double average, long count) {}
    public record Panel(Summary summary, List<ReviewView> items, boolean canReview, String note) {}

    public Panel panel(Long productId, Principal me) {
        var items = reviews.findByProduct(productId).stream()
                .map(r -> new ReviewView(r.getId(), r.getRating(), r.getComment(),
                        shortName(r.getUser().getFullName()), r.getCreatedAt().toLocalDate())).toList();
        Object[] row = reviews.summary(productId).get(0);
        var summary = new Summary(row[0] == null ? 0 : ((Number) row[0]).doubleValue(), ((Number) row[1]).longValue());

        if (me == null) return new Panel(summary, items, false, "Sign in to review a product you received.");
        User user = user(me);
        if (reviews.existsByUser_IdAndProduct_Id(user.getId(), productId))
            return new Panel(summary, items, false, "Thank you, you already reviewed this product.");
        if (!orderItems.hasReceived(user.getId(), productId, OrderStatus.DELIVERED))
            return new Panel(summary, items, false, "Only customers who received this product can review it.");
        return new Panel(summary, items, true, "");
    }

    @Transactional
    public void add(Principal me, Long productId, int rating, String comment) {
        User user = user(me);
        String text = comment.trim();
        if (rating < 1 || rating > 5) throw new IllegalArgumentException("Choose 1 to 5 stars");
        if (text.length() > 1000) throw new IllegalArgumentException("Your review is too long (1000 characters at most)");
        if (reviews.existsByUser_IdAndProduct_Id(user.getId(), productId))
            throw new IllegalArgumentException("You already reviewed this product");
        if (!orderItems.hasReceived(user.getId(), productId, OrderStatus.DELIVERED))
            throw new IllegalArgumentException("Only customers who received this product can review it");
        reviews.save(Review.builder().rating(rating).comment(text).user(user)
                .product(products.getReferenceById(productId)).build());
    }

    @Transactional
    public void delete(Long reviewId) { reviews.deleteById(reviewId); }

    private User user(Principal me) {
        return users.findByEmailIgnoreCase(me.getName())
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", me.getName()));
    }

    private static String shortName(String full) {          // "Mohamed Chaabi" -> "Mohamed C."
        String[] p = full.trim().split("\\s+");
        return p.length > 1 ? p[0] + " " + p[p.length - 1].charAt(0) + "." : p[0];
    }
}
