package com.procureflow.supplier;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "supplier_contacts")
@Getter @Setter @NoArgsConstructor
public class SupplierContact {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long supplierId;
    private String name;
    private String email;
    private String phone;
    private String position;
}
