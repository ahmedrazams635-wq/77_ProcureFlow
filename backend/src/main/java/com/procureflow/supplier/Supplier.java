package com.procureflow.supplier;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.*;

@Entity
@Table(name = "suppliers")
@Getter @Setter @NoArgsConstructor
public class Supplier {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    private String taxId;
    private String email;
    private String phone;
    private String address;
    private String category;
    @Enumerated(EnumType.STRING)
    private SupplierStatus status = SupplierStatus.PENDING;
    private Instant createdAt = Instant.now();
    @Version
    private long version;
}
