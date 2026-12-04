package in.co.sivalokam.honey.admin;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record AdminOrderResponse(
        UUID orderId,
        String status,
        Customer customer,
        List<Item> items,
        String currency,
        int totalPaise,
        OffsetDateTime createdAt
) {

    /** city comes from the customer's registration; it is null for guest orders. */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Customer(String name, String phone, String email, String city) {}

    public record Item(String productId, String name, int quantity, int lineTotalPaise) {}
}
