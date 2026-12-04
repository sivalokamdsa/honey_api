package in.co.sivalokam.honey.orders;

import in.co.sivalokam.honey.auth.AuthenticatedUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** The logged-in customer's own orders. The owner comes from the token, never from the request. */
@RestController
@RequestMapping("/api/v1/orders")
public class MyOrderController {

    private final MyOrderService service;

    public MyOrderController(MyOrderService service) {
        this.service = service;
    }

    @GetMapping
    public List<MyOrderResponse> list(@AuthenticationPrincipal AuthenticatedUser user) {
        return service.listFor(user.id());
    }
}
