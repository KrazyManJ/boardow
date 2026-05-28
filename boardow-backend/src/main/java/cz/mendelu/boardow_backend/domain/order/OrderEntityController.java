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
    @Operation(summary = "Get all orders (admin)", description = "Retrieves orders for admin. Supports server-side search, status filters and pagination: ?orderId=&status=paid,sent&page=0&size=25")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Orders retrieved successfully"),
        @ApiResponse(responseCode = "403", description = "Forbidden - Admin role required"),
        @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    @SecurityRequirement(name = "oauth2")
    public ResponseEntity<org.springframework.data.domain.Page<cz.mendelu.boardow_backend.domain.order.dto.OrderDto>> getAllOrders(
            @AuthenticationPrincipal Jwt jwt,
            @org.springframework.web.bind.annotation.RequestParam(required = false) String orderId,
            @org.springframework.web.bind.annotation.RequestParam(required = false) String status,
            @org.springframework.web.bind.annotation.RequestParam(defaultValue = "0") int page,
            @org.springframework.web.bind.annotation.RequestParam(defaultValue = "25") int size,
            @org.springframework.web.bind.annotation.RequestParam(defaultValue = "date,desc") String sort
    ) {
        java.util.List<String> statuses = null;
        if (status != null && !status.isBlank()) {
            statuses = java.util.Arrays.stream(status.split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .toList();
        }

        String[] sortParts = sort.split(",");
        String sortProp = sortParts.length > 0 ? sortParts[0] : "date";
        org.springframework.data.domain.Sort.Direction dir = org.springframework.data.domain.Sort.Direction.DESC;
        if (sortParts.length > 1 && "asc".equalsIgnoreCase(sortParts[1])) dir = org.springframework.data.domain.Sort.Direction.ASC;

        var pageable = org.springframework.data.domain.PageRequest.of(Math.max(0, page), Math.max(1, size), org.springframework.data.domain.Sort.by(dir, sortProp));

        var res = orderEntityService.getOrdersPage(orderId, statuses, pageable);
        return ResponseEntity.ok(res);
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

    @PostMapping("/{id}/pay")
    @Operation(summary = "Mark order as paid (user)", description = "Marks the specified order as paid. Can only be invoked by the order owner.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Order marked as paid"),
        @ApiResponse(responseCode = "403", description = "Forbidden - not the order owner"),
        @ApiResponse(responseCode = "404", description = "Order not found"),
        @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    @SecurityRequirement(name = "oauth2")
    public ResponseEntity<OrderEntity> payOrder(@PathVariable @Parameter(description = "Order ID") Long id, @AuthenticationPrincipal Jwt jwt) {
        String username = jwt.getClaimAsString("preferred_username");
        return ResponseEntity.ok(orderEntityService.markOrderPaid(id, username));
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

