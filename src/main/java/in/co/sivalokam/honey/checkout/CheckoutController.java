package in.co.sivalokam.honey.checkout;

import in.co.sivalokam.honey.auth.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/checkout")
public class CheckoutController {

    private final CheckoutService service;

    public CheckoutController(CheckoutService service) {
        this.service = service;
    }

    // Checkout works without a login. @AuthenticationPrincipal is null for guests.

    @PostMapping("/orders")
    public ResponseEntity<CheckoutOrderResponse> createOrder(@AuthenticationPrincipal AuthenticatedUser user,
                                                             @Valid @RequestBody CheckoutRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createOrder(request, ownerId(user)));
    }

    @PostMapping("/verify")
    public VerifyPaymentResponse verify(@AuthenticationPrincipal AuthenticatedUser user,
                                        @Valid @RequestBody VerifyPaymentRequest request) {
        return service.verifyPayment(request, ownerId(user));
    }

    private static UUID ownerId(AuthenticatedUser user) {
        return user == null ? null : user.id();
    }
}
