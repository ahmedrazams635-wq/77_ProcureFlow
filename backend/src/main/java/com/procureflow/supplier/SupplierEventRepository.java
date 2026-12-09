package com.procureflow.supplier;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SupplierEventRepository extends JpaRepository<SupplierEvent, Long> {
    List<SupplierEvent> findBySupplierIdOrderByCreatedAtDesc(Long supplierId);
}
