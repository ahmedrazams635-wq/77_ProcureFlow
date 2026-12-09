package com.procureflow.order;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface GoodsReceiptRepository extends JpaRepository<GoodsReceipt, Long> {
    List<GoodsReceipt> findByPurchaseOrderIdOrderById(Long purchaseOrderId);

    @Query(value = "select nextval('receipt_no_seq')", nativeQuery = true)
    long nextNumber();
}
