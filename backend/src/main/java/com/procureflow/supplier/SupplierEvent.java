package com.procureflow.supplier;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.*;

/** Status changes and performance ratings, forming the supplier history. */
@Entity
@Table(name = "supplier_events")
@Getter @Setter @NoArgsConstructor
public class SupplierEvent {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long supplierId;
    private String eventType;
    private String status;
    private Integer rating;
    private String comment;
    private Long actorId;
    private Instant createdAt = Instant.now();
}
