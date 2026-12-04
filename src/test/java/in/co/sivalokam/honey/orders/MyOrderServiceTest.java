package in.co.sivalokam.honey.orders;

import in.co.sivalokam.honey.checkout.StoreOrder;
import in.co.sivalokam.honey.checkout.StoreOrderItem;
import in.co.sivalokam.honey.checkout.StoreOrderRepository;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class MyOrderServiceTest {

    private final StoreOrderRepository orders = mock(StoreOrderRepository.class);
    private final MyOrderService service = new MyOrderService(orders);

    @Test
    void returnsOnlyTheCallersOrdersWithoutCustomerBlock() {
        UUID me = UUID.randomUUID();
        StoreOrder order = order(me);
        order.markPaid(OffsetDateTime.parse("2026-11-14T10:33:00Z"));
        when(orders.findByRegistrationIdOrderByCreatedAtDesc(me)).thenReturn(List.of(order));

        List<MyOrderResponse> result = service.listFor(me);

        verify(orders).findByRegistrationIdOrderByCreatedAtDesc(me);
        verify(orders, never()).findAll();
        assertThat(result).hasSize(1);
        MyOrderResponse first = result.get(0);
        assertThat(first.orderId()).isEqualTo(order.getId());
        assertThat(first.status()).isEqualTo("paid");
        assertThat(first.totalPaise()).isEqualTo(90000);
        assertThat(first.items()).containsExactly(new MyOrderResponse.Item("honey-1l", "Honey 1 L", 2, 90000));
        assertThat(first.createdAt().getOffset()).isEqualTo(ZoneOffset.UTC);
    }

    @Test
    void returnsEmptyListWhenCallerHasNoOrders() {
        UUID me = UUID.randomUUID();
        when(orders.findByRegistrationIdOrderByCreatedAtDesc(any())).thenReturn(List.of());

        assertThat(service.listFor(me)).isEmpty();
    }

    private static StoreOrder order(UUID registrationId) {
        StoreOrder o = new StoreOrder(UUID.randomUUID(), registrationId, "Ravi Kumar", "+919876543210",
                "ravi@example.com", "INR", 90000, 0, 90000, "order_" + UUID.randomUUID(),
                OffsetDateTime.parse("2026-11-14T10:32:05+00:00"));
        o.addItem(new StoreOrderItem(o, "honey-1l", "Honey 1 L", 45000, 2));
        return o;
    }
}
