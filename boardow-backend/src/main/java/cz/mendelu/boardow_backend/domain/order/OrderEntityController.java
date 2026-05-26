package cz.mendelu.boardow_backend.domain.order;

import cz.mendelu.boardow_backend.domain.order.dto.CreateOrderRequest;
import cz.mendelu.boardow_backend.domain.order.dto.CreateOrderResponse;
import cz.mendelu.boardow_backend.domain.order.dto.UpdateStatusRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.security.RolesAllowed;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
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
@Tag(name = "Orders", description = "API for managing board game orders")
public class OrderEntityController {

    private final OrderEntityService orderEntityService;

    @PostMapping
    @Operation(summary = "Create a new order", description = "Creates a new board game order for the authenticated user")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Order created successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid request"),
        @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    @SecurityRequirement(name = "oauth2")
    public ResponseEntity<CreateOrderResponse> createOrder(@RequestBody CreateOrderRequest req, @AuthenticationPrincipal Jwt jwt) {
        String username = jwt.getClaimAsString("preferred_username");
        if (username == null) {
            return ResponseEntity.badRequest().build();
        }
        var res = orderEntityService.createOrder(req, username);
        return ResponseEntity.ok(res);
    }

    @GetMapping("/me")
    @Operation(summary = "Get current user's orders", description = "Retrieves all orders for the authenticated user")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Orders retrieved successfully"),
        @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    @SecurityRequirement(name = "oauth2")
    public ResponseEntity<java.util.List<cz.mendelu.boardow_backend.domain.order.dto.OrderDto>> getMyOrders(@AuthenticationPrincipal Jwt jwt) {
        String username = jwt.getClaimAsString("preferred_username");
        return ResponseEntity.ok(orderEntityService.getOrdersForUser(username));
    }

    @GetMapping
    @RolesAllowed("admin")
    @Operation(summary = "Get all orders (admin)", description = "Retrieves orders for admin. Optionally filter by status using ?status=STATUS_NAME")
    public ResponseEntity<java.util.List<cz.mendelu.boardow_backend.domain.order.dto.OrderDto>> getAllOrders(@AuthenticationPrincipal Jwt jwt, @org.springframework.web.bind.annotation.RequestParam(required = false) String status) {
        if (status != null && !status.isBlank()) {
            return ResponseEntity.ok(orderEntityService.getOrdersByStatus(status));
        }
        return ResponseEntity.ok(orderEntityService.getAllOrders());
    }

    @GetMapping("/{id}")
    @RolesAllowed("admin")
    @Operation(summary = "Get order by ID", description = "Retrieves a specific order. Admin only.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Order retrieved successfully"),
        @ApiResponse(responseCode = "403", description = "Forbidden - Admin role required"),
        @ApiResponse(responseCode = "404", description = "Order not found"),
        @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    @SecurityRequirement(name = "oauth2")
    public ResponseEntity<OrderEntity> getOrder(@PathVariable @Parameter(description = "Order ID") Long id) {
        return orderEntityService.getOrder(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}/status")
    @RolesAllowed("admin")
    @Operation(summary = "Update order status", description = "Updates the status of an order. Admin only.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Status updated successfully"),
        @ApiResponse(responseCode = "403", description = "Forbidden - Admin role required"),
        @ApiResponse(responseCode = "404", description = "Order or status not found"),
        @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    @SecurityRequirement(name = "oauth2")
    public ResponseEntity<OrderEntity> updateStatus(@PathVariable @Parameter(description = "Order ID") Long id, @RequestBody UpdateStatusRequest req) {
        return ResponseEntity.ok(orderEntityService.updateStatus(id, req));
    }

    @GetMapping("/statuses")
    @Operation(summary = "Get all statuses", description = "Retrieves all available order statuses")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Statuses retrieved successfully"),
        @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    @SecurityRequirement(name = "oauth2")
    public ResponseEntity<List<Status>> getStatuses() {
        return ResponseEntity.ok(orderEntityService.getStatuses());
    }

    @GetMapping("/overdue")
    @RolesAllowed("admin")
    @Operation(summary = "Get overdue orders", description = "Retrieves all overdue orders. Admin only.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Overdue orders retrieved successfully"),
        @ApiResponse(responseCode = "403", description = "Forbidden - Admin role required"),
        @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    @SecurityRequirement(name = "oauth2")
    public ResponseEntity<List<OrderEntity>> getOverdue() {
        return ResponseEntity.ok(orderEntityService.getOverdueOrders());
    }

}

