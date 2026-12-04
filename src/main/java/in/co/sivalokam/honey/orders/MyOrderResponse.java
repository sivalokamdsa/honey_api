package in.co.sivalokam.honey.orders;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/** One of the caller's own orders. No customer block: the caller is the customer. */
public record MyOrderResponse(
        UUID orderId,
        String status,
        List<Item> items,
        String currency,
        int totalPaise,
        OffsetDateTime createdAt
) {

    public record Item(String productId, String name, int quantity, int lineTotalPaise) {}
}
