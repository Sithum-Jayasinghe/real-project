package com.smartorder.inventoryservice.repository;

import com.smartorder.inventoryservice.domain.Product;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {

    List<Product> findAllByOrderByProductNameAsc();

    Optional<Product> findByProductName(String productName);

    boolean existsByProductName(String productName);

    /**
     * Pessimistic write lock: when two orders compete for the same product,
     * the second transaction waits instead of overselling.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Product p where p.id = :id")
    Optional<Product> findByIdForUpdate(@Param("id") Long id);
}
