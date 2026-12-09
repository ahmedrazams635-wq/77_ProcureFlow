package com.procureflow.supplier;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.*;

@Entity
@Table(name = "supplier_documents")
@Getter @Setter @NoArgsConstructor
public class SupplierDocument {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long supplierId;
    private String originalName;
    private String storedName;
    private String contentType;
    private long sizeBytes;
    private Long uploadedBy;
    private Instant uploadedAt = Instant.now();
}
