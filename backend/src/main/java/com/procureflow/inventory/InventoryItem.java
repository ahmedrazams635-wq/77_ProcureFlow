package com.procureflow.inventory;

import jakarta.persistence.*;
import java.math.BigDecimal;
import lombok.*;

@Entity
@Table(name = "inventory_items")
@Getter @Setter @NoArgsConstructor
public class InventoryItem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String sku;
    private String description;
    private BigDecimal onHand = BigDecimal.ZERO;
    private BigDecimal damaged = BigDecimal.ZERO;
    private BigDecimal reorderLevel = BigDecimal.ZERO;
    @Version
    private long version;
}
