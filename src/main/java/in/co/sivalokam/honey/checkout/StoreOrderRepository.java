package in.co.sivalokam.honey.checkout;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StoreOrderRepository extends JpaRepository<StoreOrder, UUID> {

    Optional<StoreOrder> findByRazorpayOrderId(String razorpayOrderId);

    /** Row lock so that concurrent verify/webhook calls for one order run one at a time. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from StoreOrder o where o.id = :id")
    Optional<StoreOrder> findByIdForUpdate(@Param("id") UUID id);

    /** Orders placed in [from, to), newest first, with their items loaded. For the admin order list. */
    /** The orders one customer placed, newest first, with their items loaded. For the My Orders list. */
    @EntityGraph(attributePaths = "items")
    List<StoreOrder> findByRegistrationIdOrderByCreatedAtDesc(UUID registrationId);

    @EntityGraph(attributePaths = "items")
    @Query("select o from StoreOrder o where o.createdAt >= :from and o.createdAt < :to and o.status in :statuses order by o.createdAt desc")
    List<StoreOrder> findPlacedBetween(@Param("from") OffsetDateTime from,
                                       @Param("to") OffsetDateTime to,
                                       @Param("statuses") Collection<OrderStatus> statuses);
}
