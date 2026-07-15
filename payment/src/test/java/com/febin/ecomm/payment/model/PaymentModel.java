package com.febin.ecomm.payment.model;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "payments")
@Getter @Setter
@NoArgsConstructor
@AllArgsConstructor
public class PaymentModel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_id", nullable = false, unique = true)
    private Long orderId;

    @Column(nullable = false)
    private String gatewayTransactionId; // e.g. Stripe Intent key string: ch_3Mxs...

    @Column(nullable = false)
    private String paymentMethod; // STRIPE, RAZORPAY, PAYPAL

    @Column(nullable = false)
    private BigDecimal amountPaid;

    @Column(nullable = false)
    private String gatewayStatus; // succeeded, failed, pending

    private LocalDateTime processedAt = LocalDateTime.now();
}
