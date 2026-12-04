package in.co.sivalokam.honey.orders;

import in.co.sivalokam.honey.checkout.StoreOrder;
import in.co.sivalokam.honey.checkout.StoreOrderItem;
import in.co.sivalokam.honey.checkout.StoreOrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class MyOrderService {

    private final StoreOrderRepository orders;

    public MyOrderService(StoreOrderRepository orders) {
        this.orders = orders;
    }

    /** The orders placed by this registration, newest first. Guest orders never match. */
    @Transactional(readOnly = true)
    public List<MyOrderResponse> listFor(UUID registrationId) {
        return orders.findByRegistrationIdOrderByCreatedAtDesc(registrationId).stream()
                .map(MyOrderService::toResponse)
                .toList();
    }

    private static MyOrderResponse toResponse(StoreOrder o) {
        List<MyOrderResponse.Item> items = o.getItems().stream()
                .map(MyOrderService::toItem)
                .toList();
        return new MyOrderResponse(
                o.getId(),
                o.getStatus().name().toLowerCase(Locale.ROOT),
                items,
                o.getCurrency(),
                o.getTotalPaise(),
                o.getCreatedAt().withOffsetSameInstant(ZoneOffset.UTC));
    }

    private static MyOrderResponse.Item toItem(StoreOrderItem i) {
        return new MyOrderResponse.Item(i.getProductId(), i.getProductName(), i.getQuantity(), i.getLineTotalPaise());
    }
}
