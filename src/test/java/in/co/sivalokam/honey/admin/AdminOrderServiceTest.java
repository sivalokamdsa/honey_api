package in.co.sivalokam.honey.admin;

import in.co.sivalokam.honey.checkout.OrderStatus;
import in.co.sivalokam.honey.checkout.StoreOrder;
import in.co.sivalokam.honey.checkout.StoreOrderItem;
import in.co.sivalokam.honey.checkout.StoreOrderRepository;
import in.co.sivalokam.honey.common.ApiException;
import in.co.sivalokam.honey.registrations.Registration;
import in.co.sivalokam.honey.registrations.RegistrationRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.*;

class AdminOrderServiceTest {

    private final StoreOrderRepository orders = mock(StoreOrderRepository.class);
    private final RegistrationRepository registrations = mock(RegistrationRepository.class);
    private final AdminOrderService service = new AdminOrderService(orders, registrations);

    @Test
    void mapsOrderWithCityFromRegistrationAndNullCityForGuests() {
        UUID registrationId = UUID.randomUUID();
        StoreOrder withAccount = order(registrationId, "Ravi Kumar", "ravi@example.com");
        StoreOrder guest = order(null, "Guest Buyer", null);
        withAccount.markPaid(OffsetDateTime.parse("2026-11-14T10:33:00Z"));

        when(orders.findPlacedBetween(any(), any(), anyCollection())).thenReturn(List.of(withAccount, guest));
        Registration reg = registration(registrationId, "Hyderabad");
        when(registrations.findAllById(anyCollection())).thenReturn(List.of(reg));

        List<AdminOrderResponse> result = service.listOrders(null, null, null);

        assertThat(result).hasSize(2);
        AdminOrderResponse first = result.get(0);
        assertThat(first.status()).isEqualTo("paid");
        assertThat(first.customer().city()).isEqualTo("Hyderabad");
        assertThat(first.customer().email()).isEqualTo("ravi@example.com");
        assertThat(first.items()).containsExactly(new AdminOrderResponse.Item("honey-1l", "Honey 1 L", 2, 90000));
        assertThat(first.createdAt().getOffset()).isEqualTo(ZoneOffset.UTC);

        AdminOrderResponse guestRow = result.get(1);
        assertThat(guestRow.status()).isEqualTo("created");
        assertThat(guestRow.customer().city()).isNull();
        assertThat(guestRow.customer().email()).isNull();
    }

    @Test
    void dateRangeIsInclusiveOfWholeIndianDays() {
        when(orders.findPlacedBetween(any(), any(), anyCollection())).thenReturn(List.of());

        service.listOrders("2026-11-01", "2026-11-30", null);

        ArgumentCaptor<OffsetDateTime> from = ArgumentCaptor.forClass(OffsetDateTime.class);
        ArgumentCaptor<OffsetDateTime> to = ArgumentCaptor.forClass(OffsetDateTime.class);
        verify(orders).findPlacedBetween(from.capture(), to.capture(), anyCollection());
        assertThat(from.getValue()).isEqualTo(OffsetDateTime.parse("2026-11-01T00:00:00+05:30"));
        // endDate is inclusive, so the window ends at the start of the next day
        assertThat(to.getValue()).isEqualTo(OffsetDateTime.parse("2026-12-01T00:00:00+05:30"));
    }

    @Test
    void omittedFiltersMeanAllStatusesAndNoDateBounds() {
        when(orders.findPlacedBetween(any(), any(), anyCollection())).thenReturn(List.of());

        service.listOrders("", "  ", "");

        ArgumentCaptor<Collection<OrderStatus>> statuses = ArgumentCaptor.forClass(Collection.class);
        verify(orders).findPlacedBetween(any(), any(), statuses.capture());
        assertThat(statuses.getValue()).containsExactlyInAnyOrder(OrderStatus.values());
        verify(registrations, never()).findAllById(anyCollection());
    }

    @Test
    void rejectsBadFiltersWithFieldErrors() {
        assertThatThrownBy(() -> service.listOrders("2026-13-01", null, null))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getErrors()).containsOnlyKeys("startDate"));

        assertThatThrownBy(() -> service.listOrders("2026-11-30", "2026-11-01", null))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getErrors()).containsOnlyKeys("endDate"));

        assertThatThrownBy(() -> service.listOrders(null, null, "shipped"))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getErrors()).containsOnlyKeys("status"));

        verifyNoInteractions(orders);
    }

    private static Registration registration(UUID id, String city) {
        Registration reg = mock(Registration.class);
        when(reg.getId()).thenReturn(id);
        when(reg.getCity()).thenReturn(city);
        return reg;
    }

    private static StoreOrder order(UUID registrationId, String name, String email) {
        StoreOrder o = new StoreOrder(UUID.randomUUID(), registrationId, name, "+919876543210", email,
                "INR", 90000, 0, 90000, "order_" + UUID.randomUUID(),
                OffsetDateTime.parse("2026-11-14T10:32:05Z"));
        o.addItem(new StoreOrderItem(o, "honey-1l", "Honey 1 L", 45000, 2));
        return o;
    }
}
