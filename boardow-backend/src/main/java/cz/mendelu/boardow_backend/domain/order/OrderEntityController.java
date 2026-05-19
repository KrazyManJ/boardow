package cz.mendelu.boardow_backend.domain.order;

import cz.mendelu.boardow_backend.domain.order.dto.CreateOrderRequest;
import cz.mendelu.boardow_backend.domain.order.dto.CreateOrderResponse;
import cz.mendelu.boardow_backend.domain.order.dto.UpdateStatusRequest;
import java.security.Principal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Validated
@RequestMapping("orders")
@RequiredArgsConstructor
public class OrderEntityController {

    private final OrderEntityService orderEntityService;

    @PostMapping
    public ResponseEntity<CreateOrderResponse> createOrder(@RequestBody CreateOrderRequest req, Principal principal) {
        String username = principal != null ? principal.getName() : req.getUsername();
        if (username == null) {
            return ResponseEntity.badRequest().build();
        }
        var res = orderEntityService.createOrder(req, username);
        return ResponseEntity.ok(res);
    }

    @GetMapping("/me")
    public ResponseEntity<List<OrderEntity>> getMyOrders(Principal principal) {
        if (principal == null) {
            return ResponseEntity.status(401).build();
        }
        return ResponseEntity.ok(orderEntityService.getOrdersForUser(principal.getName()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrderEntity> getOrder(@PathVariable Long id) {
        return orderEntityService.getOrder(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<OrderEntity> updateStatus(@PathVariable Long id, @RequestBody UpdateStatusRequest req) {
        return ResponseEntity.ok(orderEntityService.updateStatus(id, req));
    }

    @GetMapping("/statuses")
    public ResponseEntity<List<Status>> getStatuses() {
        return ResponseEntity.ok(orderEntityService.getStatuses());
    }

    @GetMapping("/overdue")
    public ResponseEntity<List<OrderEntity>> getOverdue() {
        return ResponseEntity.ok(orderEntityService.getOverdueOrders());
    }

}

