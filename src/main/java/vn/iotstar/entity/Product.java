package vn.iotstar.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "dt_catalog_items",
        indexes = {
                @Index(name = "idx_dt_items_name", columnList = "item_name"),
                @Index(name = "idx_dt_items_group", columnList = "group_id")
        })
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Product {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "item_id")
    private Long id;

    @Column(name = "item_name", nullable = false, columnDefinition = "nvarchar(500)")
    private String name;

    @Column(name = "sku_code", length = 64)
    private String sku;

    @Column(name = "item_desc", columnDefinition = "nvarchar(2000)")
    private String description;

    @Column(name = "unit_price", nullable = false, precision = 18, scale = 2)
    private BigDecimal price;

    @Column(name = "qty_in_stock")
    @Builder.Default
    private Integer stockQuantity = 10;

    @Column(name = "cover_image", length = 500)
    private String imageUrl;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "group_id")
    private Category category;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_account_id", nullable = false)
    private User user;

    @Builder.Default
    @Column(name = "published_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public int safeStock() {
        return stockQuantity != null ? stockQuantity : 0;
    }
}
