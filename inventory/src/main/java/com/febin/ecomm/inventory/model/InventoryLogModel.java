package com.febin.ecomm.inventory.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "inventory_logs")
@Getter @Setter
@NoArgsConstructor
@AllArgsConstructor
public class InventoryLogModel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(nullable = false)
    private Integer quantityChange; // Positive value increases stock, negative decreases it

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private InventoryChangeReason reason;

    private LocalDateTime timestamp = LocalDateTime.now();
}
