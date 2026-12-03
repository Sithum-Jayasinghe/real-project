package com.smartorder.inventoryservice.repository;

import com.smartorder.inventoryservice.domain.ProcessedOrder;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProcessedOrderRepository extends JpaRepository<ProcessedOrder, Long> {

    boolean existsByOrderId(Long orderId);
}
