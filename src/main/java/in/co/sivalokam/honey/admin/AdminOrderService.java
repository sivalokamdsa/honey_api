package in.co.sivalokam.honey.admin;

import in.co.sivalokam.honey.checkout.OrderStatus;
import in.co.sivalokam.honey.checkout.StoreOrder;
import in.co.sivalokam.honey.checkout.StoreOrderItem;
import in.co.sivalokam.honey.checkout.StoreOrderRepository;
import in.co.sivalokam.honey.common.ApiException;
import in.co.sivalokam.honey.registrations.Registration;
import in.co.sivalokam.honey.registrations.RegistrationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.*;

@Service
public class AdminOrderService {

    /** Dates in the filter are Indian calendar days, so "2026-11-14" means IST midnight to midnight. */
    static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Kolkata");

    private static final OffsetDateTime NO_LOWER_BOUND = OffsetDateTime.of(1970, 1, 1, 0, 0, 0, 0, ZoneOffset.UTC);
    private static final OffsetDateTime NO_UPPER_BOUND = OffsetDateTime.of(9999, 12, 31, 0, 0, 0, 0, ZoneOffset.UTC);

    private final StoreOrderRepository orders;
    private final RegistrationRepository registrations;

    public AdminOrderService(StoreOrderRepository orders, RegistrationRepository registrations) {
        this.orders = orders;
        this.registrations = registrations;
    }

    /** Newest first. Blank filters are treated as absent. */
    @Transactional(readOnly = true)
    public List<AdminOrderResponse> listOrders(String startDate, String endDate, String status) {
        Map<String, String> errors = new LinkedHashMap<>();
        LocalDate start = parseDate("startDate", startDate, errors);
        LocalDate end = parseDate("endDate", endDate, errors);
        if (start != null && end != null && end.isBefore(start)) {
            errors.putIfAbsent("endDate", "endDate must be on or after startDate");
        }
        List<OrderStatus> statuses = parseStatus(status, errors);
        if (!errors.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Some filters need fixing", errors);
        }

        OffsetDateTime from = start == null ? NO_LOWER_BOUND : start.atStartOfDay(BUSINESS_ZONE).toOffsetDateTime();
        OffsetDateTime to = end == null ? NO_UPPER_BOUND : end.plusDays(1).atStartOfDay(BUSINESS_ZONE).toOffsetDateTime();

        List<StoreOrder> found = orders.findPlacedBetween(from, to, statuses);
        Map<UUID, String> cityByRegistration = citiesFor(found);

        return found.stream()
                .map(o -> toResponse(o, cityByRegistration.get(o.getRegistrationId())))
                .toList();
    }

    private Map<UUID, String> citiesFor(List<StoreOrder> found) {
        Set<UUID> ids = new HashSet<>();
        for (StoreOrder o : found) {
            if (o.getRegistrationId() != null) {
                ids.add(o.getRegistrationId());
            }
        }
        Map<UUID, String> cities = new HashMap<>();
        if (ids.isEmpty()) {
            return cities;
        }
        // A HashMap, not Collectors.toMap: a null city is valid and toMap rejects null values.
        for (Registration r : registrations.findAllById(ids)) {
            cities.put(r.getId(), r.getCity());
        }
        return cities;
    }

    private static AdminOrderResponse toResponse(StoreOrder o, String city) {
        AdminOrderResponse.Customer customer = new AdminOrderResponse.Customer(
                o.getCustomerName(), o.getCustomerPhone(), o.getCustomerEmail(), city);
        List<AdminOrderResponse.Item> items = o.getItems().stream()
                .map(AdminOrderService::toItem)
                .toList();
        return new AdminOrderResponse(
                o.getId(),
                o.getStatus().name().toLowerCase(Locale.ROOT),
                customer,
                items,
                o.getCurrency(),
                o.getTotalPaise(),
                o.getCreatedAt().withOffsetSameInstant(ZoneOffset.UTC));
    }

    private static AdminOrderResponse.Item toItem(StoreOrderItem i) {
        return new AdminOrderResponse.Item(i.getProductId(), i.getProductName(), i.getQuantity(), i.getLineTotalPaise());
    }

    private static LocalDate parseDate(String field, String raw, Map<String, String> errors) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(raw.strip());
        } catch (DateTimeParseException e) {
            errors.putIfAbsent(field, "Use the format yyyy-mm-dd");
            return null;
        }
    }

    /** Exact match against the lowercase status names, e.g. "created" or "paid". Blank means all. */
    private static List<OrderStatus> parseStatus(String raw, Map<String, String> errors) {
        if (raw == null || raw.isBlank()) {
            return List.of(OrderStatus.values());
        }
        for (OrderStatus s : OrderStatus.values()) {
            if (s.name().toLowerCase(Locale.ROOT).equals(raw.strip())) {
                return List.of(s);
            }
        }
        errors.putIfAbsent("status", "Use one of: created, paid");
        return List.of();
    }
}
