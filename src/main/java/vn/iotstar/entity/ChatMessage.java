package vn.iotstar.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "dt_ticket_messages",
        indexes = @Index(name = "idx_dt_messages_ticket_sent", columnList = "ticket_id,sent_at"))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChatMessage {

    public enum MessageType {
        CHAT,
        IMAGE,
        JOIN,
        LEAVE,
        TYPING,
        STATUS,
        CLOSE
    }

    public enum SenderRole {
        CUSTOMER,
        SUPPORT,
        SYSTEM
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "msg_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ticket_id", nullable = false)
    private SupportRoom room;

    @Column(name = "author_login", length = 80)
    private String senderUsername;

    @Column(name = "author_display_name", nullable = false, columnDefinition = "nvarchar(120)")
    private String senderName;

    @Enumerated(EnumType.STRING)
    @Column(name = "author_kind", nullable = false, length = 20)
    private SenderRole senderRole;

    @Column(name = "body_text", nullable = false, columnDefinition = "nvarchar(2000)")
    private String content;

    @Column(name = "media_path", length = 500)
    private String attachmentUrl;

    @Column(name = "media_filename", columnDefinition = "nvarchar(255)")
    private String attachmentName;

    @Column(name = "media_mime", length = 80)
    private String attachmentMimeType;

    @Enumerated(EnumType.STRING)
    @Column(name = "msg_kind", nullable = false, length = 20)
    private MessageType type;

    @CreationTimestamp
    @Column(name = "sent_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
