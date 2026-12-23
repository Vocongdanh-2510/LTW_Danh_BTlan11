package vn.iotstar.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "dt_product_groups",
        indexes = @Index(name = "idx_dt_groups_slug", columnList = "group_slug", unique = true))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Category {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "group_id")
    private Long id;

    @Column(name = "group_name", nullable = false, columnDefinition = "nvarchar(150)")
    private String name;

    @Column(name = "group_slug", nullable = false, unique = true, length = 160)
    private String slug;

    @Column(name = "summary", columnDefinition = "nvarchar(600)")
    private String description;

    @Column(name = "badge_icon", length = 40)
    private String icon;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
