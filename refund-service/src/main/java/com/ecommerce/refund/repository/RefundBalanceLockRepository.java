
package com.ecommerce.refund.repository;

import com.ecommerce.refund.entity.RefundBalanceLock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface RefundBalanceLockRepository
        extends JpaRepository<RefundBalanceLock, Long> {

    @Modifying
    @Query(value = """
            INSERT IGNORE INTO refund_balance_locks (payment_id)
            VALUES (:paymentId)
            """, nativeQuery = true)
    void createLockIfNotExists(@Param("paymentId") Long paymentId);

    @Query(value = """
            SELECT payment_id
            FROM refund_balance_locks
            WHERE payment_id = :paymentId
            FOR UPDATE
            """, nativeQuery = true)
    Long lockPayment(@Param("paymentId") Long paymentId);
}
