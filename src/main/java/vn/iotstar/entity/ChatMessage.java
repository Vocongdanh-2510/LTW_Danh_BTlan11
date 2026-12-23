package vn.iotstar.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "chat_messages")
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
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "room_id", nullable = false)
    private SupportRoom room;

    @Column(name = "sender_username", length = 80)
    private String senderUsername;

    @Column(name = "sender_name", nullable = false, columnDefinition = "nvarchar(120)")
    private String senderName;

    @Enumerated(EnumType.STRING)
    @Column(name = "sender_role", nullable = false, length = 20)
    private SenderRole senderRole;

    @Column(name = "content", nullable = false, columnDefinition = "nvarchar(2000)")
    private String content;

    @Column(name = "attachment_url", length = 500)
    private String attachmentUrl;

    @Column(name = "attachment_name", columnDefinition = "nvarchar(255)")
    private String attachmentName;

    @Column(name = "attachment_mime", length = 80)
    private String attachmentMimeType;

    @Enumerated(EnumType.STRING)
    @Column(name = "message_type", nullable = false, length = 20)
    private MessageType type;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
