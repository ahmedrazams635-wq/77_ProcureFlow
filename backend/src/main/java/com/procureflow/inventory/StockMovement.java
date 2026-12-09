package com.procureflow.inventory;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import lombok.*;

@Entity
@Table(name = "stock_movements")
@Getter @Setter @NoArgsConstructor
public class StockMovement {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long inventoryItemId;
    private String movementType;
    private BigDecimal quantity;
    private String reference;
    private Long actorId;
    private Instant createdAt = Instant.now();
}
