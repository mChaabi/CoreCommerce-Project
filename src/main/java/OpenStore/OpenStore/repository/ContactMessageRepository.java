package OpenStore.OpenStore.repository;

import OpenStore.OpenStore.entity.ContactMessage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ContactMessageRepository extends JpaRepository<ContactMessage, Long> {
    List<ContactMessage> findAllByOrderByCreatedAtDesc();
    List<ContactMessage> findByAnsweredOrderByCreatedAtDesc(boolean answered);
    long countByAnswered(boolean answered);
}
