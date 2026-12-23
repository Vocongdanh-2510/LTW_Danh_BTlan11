package vn.iotstar.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "dt_support_tickets",
        indexes = {
                @Index(name = "idx_dt_tickets_status_activity", columnList = "ticket_status,last_activity_at"),
                @Index(name = "idx_dt_tickets_customer", columnList = "customer_account_id")
        })
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SupportRoom {

    public enum RoomStatus {
        WAITING,
        ACTIVE,
        WAITING_CUSTOMER,
        RESOLVED,
        CLOSED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ticket_id")
    private Long id;

    @Column(name = "ticket_code", nullable = false, unique = true, length = 40)
    private String roomCode;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_account_id")
    private User customer;

    @Column(name = "customer_display_name", nullable = false, columnDefinition = "nvarchar(120)")
    private String customerName;

    @Column(name = "subject_line", nullable = false, columnDefinition = "nvarchar(200)")
    private String topic;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "linked_item_id")
    private Product product;

    @Enumerated(EnumType.STRING)
    @Column(name = "ticket_status", nullable = false, length = 30)
    @Builder.Default
    private RoomStatus status = RoomStatus.WAITING;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "handler_account_id")
    private User assignedAgent;

    @Column(name = "handler_display_name", columnDefinition = "nvarchar(120)")
    private String assignedAgentName;

    @Column(name = "last_preview", columnDefinition = "nvarchar(500)")
    private String lastMessage;

    @Column(name = "staff_unread_cnt", nullable = false)
    @Builder.Default
    private int unreadCount = 0;

    @Column(name = "customer_unread_cnt")
    @Builder.Default
    private Integer customerUnreadCount = 0;

    @CreationTimestamp
    @Column(name = "opened_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "last_activity_at", nullable = false)
    private LocalDateTime updatedAt;

    public int safeCustomerUnread() {
        return customerUnreadCount != null ? customerUnreadCount : 0;
    }
}
