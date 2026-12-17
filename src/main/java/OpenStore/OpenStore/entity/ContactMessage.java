package OpenStore.OpenStore.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "contact_messages")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ContactMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100) private String name;
    @Column(nullable = false, length = 150) private String email;
    @Column(length = 30) private String phone;
    @Column(nullable = false, length = 2000) private String message;
    @Column(nullable = false) private boolean answered;
    @CreationTimestamp
    @Column(updatable = false) private LocalDateTime createdAt;

    /** Phone in WhatsApp format (0600171536 becomes 212600171536), or null when there is none. */
    public String getWhatsappNumber() {
        if (phone == null || phone.isBlank()) return null;
        String d = phone.replaceAll("\\D", "");
        if (d.startsWith("00")) d = d.substring(2);
        else if (d.startsWith("0")) d = "212" + d.substring(1);
        return d.length() >= 8 ? d : null;
    }
}
