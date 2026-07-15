package com.febin.ecomm.order.model;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;

@Entity
@Table(name = "order_items")
@Getter @Setter
@NoArgsConstructor
@AllArgsConstructor
public class OrderItemModel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    @ToString.Exclude
    private OrderModel order;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    // Multi-Vendor Architecture tracking tag: Points to the specific shop
    @Column(name = "shop_id", nullable = false)
    private Long shopId;

    @Column(nullable = false)
    private Integer quantity;

    @Column(nullable = false)
    private BigDecimal priceSnapshot; // Locks in the exact purchase price
}
