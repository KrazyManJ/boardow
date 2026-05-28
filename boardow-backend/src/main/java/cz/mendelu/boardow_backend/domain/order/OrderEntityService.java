package cz.mendelu.boardow_backend.domain.order;

import cz.mendelu.boardow_backend.domain.inventory.InventoryRecord;
import cz.mendelu.boardow_backend.domain.inventory.InventoryRecordRepository;
import cz.mendelu.boardow_backend.domain.order.dto.CreateOrderRequest;
import cz.mendelu.boardow_backend.domain.order.dto.CreateOrderResponse;
import cz.mendelu.boardow_backend.domain.order.dto.UpdateStatusRequest;
import cz.mendelu.boardow_backend.domain.user.UserAccount;
import cz.mendelu.boardow_backend.domain.user.UserAccountRepository;
import cz.mendelu.boardow_backend.utils.CacheUtils;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.StreamSupport;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.CacheManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
@Transactional
@RequiredArgsConstructor
public class OrderEntityService {

    private static final Logger log = LoggerFactory.getLogger(OrderEntityService.class);

    private final OrderEntityRepository orderEntityRepository;
    private final StatusRepository statusRepository;
    private final BoardGameOrderRepository boardGameOrderRepository;
    private final InventoryRecordRepository inventoryRecordRepository;
    private final cz.mendelu.boardow_backend.domain.inventory.InventoryStockService inventoryStockService;
    private final UserAccountRepository userAccountRepository;
    private final CacheManager cacheManager;

    private static final java.util.List<String> ACTIVE_ORDER_STATUSES = java.util.List.of("created", "paid", "sent", "delivered", "overdue");

    public CreateOrderResponse createOrder(CreateOrderRequest request, String username) {
        log.info("Creating order for user {} with {} items, returnDate={}", username, request.getItems() == null ? 0 : request.getItems().size(), request.getReturnDate());
        try {
            UserAccount user = findUserByUsername(username);
            Status createdStatus = getStatusByName("created");

            OrderEntity order = buildAndSaveOrder(request, user, createdStatus);

            if (request.getItems() != null) {
                for (var item : request.getItems()) {
                    log.info("Processing order item: boardGameId={}, qty={}", item.getBoardGameId(), item.getQuantity());
                    processOrderItem(order, item.getBoardGameId(), item.getQuantity());
                }
            }

            log.info("Order created with id={}", order.getId());
            CacheUtils.evictAllAfterCommit(cacheManager, "orders");
            return new CreateOrderResponse(order.getId());
        } catch (Exception ex) {
            log.error("Failed to create order for user {}", username, ex);
            throw ex;
        }
    }

    private UserAccount findUserByUsername(String username) {
        return userAccountRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "User not found: " + username));
    }

    private Status getStatusByName(String name) {
        return statusRepository.findByName(name)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                        "Status '" + name + "' not present"));
    }

    private OrderEntity buildAndSaveOrder(CreateOrderRequest request, UserAccount user, Status status) {
        OrderEntity order = new OrderEntity();
        order.setDate(LocalDateTime.now());
        if (request.getReturnDate() != null) {
            try {
                order.setReturnDate(LocalDateTime.parse(request.getReturnDate()));
            } catch (Exception ex) {
                try {
                    java.time.LocalDate d = java.time.LocalDate.parse(request.getReturnDate());
                    order.setReturnDate(d.atStartOfDay());
                } catch (Exception ex2) {
                }
            }
        }
        order.setStatus(status);
        order.setUser(user);
        return orderEntityRepository.save(order);
    }

    private void processOrderItem(OrderEntity order, Long boardGameId, Integer qty) {
        // lock inventory row to avoid race conditions with concurrent order creation
        InventoryRecord inv = inventoryRecordRepository.findByBoardGameIdForUpdate(boardGameId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "No inventory for board game " + boardGameId));

        if (inv.getBoardGame() == null) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Inventory record has no board game linked: " + inv.getId());
        }
        int availableQuantity = inventoryStockService.computeAvailableStock(inv);

        if (availableQuantity < qty) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Insufficient availability for board game " + boardGameId +
                    ". Available: " + availableQuantity + ", Requested: " + qty);
        }

        saveBoardGameOrder(order, inv, qty);
    }



    private void saveBoardGameOrder(OrderEntity order, InventoryRecord inv, Integer qty) {
        BoardGameOrder bgo = new BoardGameOrder();
        BoardGameOrderId id = new BoardGameOrderId();
        id.setBoardGameId(inv.getBoardGame().getId());
        id.setOrderId(order.getId());
        log.info("Saving BoardGameOrder for boardGameId={} orderId={} qty={}", id.getBoardGameId(), id.getOrderId(), qty);
        bgo.setId(id);
        bgo.setBoardGame(inv.getBoardGame());
        bgo.setOrder(order);
        bgo.setPricePerPiece(inv.getPricePerPiecePerDay());
        bgo.setQuantity(qty);
        boardGameOrderRepository.save(bgo);
    }

    public java.util.List<cz.mendelu.boardow_backend.domain.order.dto.OrderDto> getOrdersForUser(String username) {
        UserAccount user = userAccountRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "User not found: " + username));
        var orders = orderEntityRepository.findByUser_Id(user.getId());

        var result = new java.util.ArrayList<cz.mendelu.boardow_backend.domain.order.dto.OrderDto>();
        for (var o : orders) {
            result.add(mapToDto(o));
        }
        return result;
    }

    @Cacheable(value = "orders", key = "#statusName")
    public java.util.List<cz.mendelu.boardow_backend.domain.order.dto.OrderDto> getOrdersByStatus(String statusName) {
        var orders = orderEntityRepository.findByStatus_Name(statusName);
        var result = new java.util.ArrayList<cz.mendelu.boardow_backend.domain.order.dto.OrderDto>();
        for (var o : orders) result.add(mapToDto(o));
        return result;
    }

    @Cacheable("orders")
    public java.util.List<cz.mendelu.boardow_backend.domain.order.dto.OrderDto> getAllOrders() {
        var orders = new java.util.ArrayList<OrderEntity>();
        orderEntityRepository.findAll().forEach(orders::add);
        var result = new java.util.ArrayList<cz.mendelu.boardow_backend.domain.order.dto.OrderDto>();
        for (var o : orders) result.add(mapToDto(o));
        return result;
    }

    public org.springframework.data.domain.Page<cz.mendelu.boardow_backend.domain.order.dto.OrderDto> getOrdersPage(String orderId, java.util.List<String> statuses, org.springframework.data.domain.Pageable pageable) {
        // If orderId provided, perform prefix search (allows incremental searching while typing numbers)
        if (orderId != null && !orderId.isBlank()) {
            String prefix = orderId.trim();
            // only digits are useful for id search; if prefix contains non-digits, return empty page
            if (!prefix.chars().allMatch(Character::isDigit)) {
                return new org.springframework.data.domain.PageImpl<>(java.util.List.of(), pageable, 0);
            }
            var pageRes = orderEntityRepository.findByOrderIdPrefix(prefix, pageable);
            return pageRes.map(this::mapToDto);
        }

        if (statuses != null && !statuses.isEmpty()) {
            var pageRes = orderEntityRepository.findByStatus_NameIn(statuses, pageable);
            return pageRes.map(this::mapToDto);
        }

        var allPage = orderEntityRepository.findAll(pageable);
        return allPage.map(this::mapToDto);
    }

    private cz.mendelu.boardow_backend.domain.order.dto.OrderDto mapToDto(OrderEntity o) {
        var dto = new cz.mendelu.boardow_backend.domain.order.dto.OrderDto();
        dto.setId(o.getId());
        dto.setDate(o.getDate());
        dto.setReturnDate(o.getReturnDate());
        dto.setStatusName(o.getStatus() == null ? null : o.getStatus().getName());
        dto.setUsername(o.getUser() == null ? null : o.getUser().getUsername());
        dto.setUserDisplayName(o.getUser() == null ? null : ((o.getUser().getFirstName() == null ? "" : o.getUser().getFirstName()) + (o.getUser().getLastName() == null ? "" : " " + o.getUser().getLastName())));

        var items = boardGameOrderRepository.findByOrder_Id(o.getId());
        var itemDtos = new java.util.ArrayList<cz.mendelu.boardow_backend.domain.order.dto.OrderItemDetailDto>();
        for (var bgo : items) {
            var it = new cz.mendelu.boardow_backend.domain.order.dto.OrderItemDetailDto();
            it.setBoardGameId(bgo.getBoardGame() == null ? null : bgo.getBoardGame().getId());
            it.setBoardGameName(bgo.getBoardGame() == null ? null : bgo.getBoardGame().getDetailsName());
            it.setQuantity(bgo.getQuantity());
            it.setPricePerPiece(bgo.getPricePerPiece());
            itemDtos.add(it);
        }
        dto.setItems(itemDtos);
        return dto;
    }

    public Optional<OrderEntity> getOrder(Long id) {
        return orderEntityRepository.findById(id);
    }

    public OrderEntity updateStatus(Long orderId, UpdateStatusRequest req) {
        OrderEntity order = orderEntityRepository.findById(orderId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                "Order not found: " + orderId));
        Status status = statusRepository.findById(req.getStatusId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                "Status not found: " + req.getStatusId()));
         order.setStatus(status);
         var result = orderEntityRepository.save(order);
         CacheUtils.evictAllAfterCommit(cacheManager, "orders");
         return result;
    }

    @Cacheable("statuses")
    public List<Status> getStatuses() {
        return StreamSupport.stream(statusRepository.findAll().spliterator(), false).toList();
    }

    @Cacheable(value = "orders", key = "'overdue'")
    public List<OrderEntity> getOverdueOrders() {
        return orderEntityRepository.findByStatus_Name("overdue");
    }

    public OrderEntity markOrderPaid(Long orderId, String username) {
        OrderEntity order = orderEntityRepository.findById(orderId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                "Order not found: " + orderId));

        if (order.getUser() == null || !username.equals(order.getUser().getUsername())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You are not allowed to pay this order");
        }

        Status paidStatus = statusRepository.findByName("paid")
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Status 'paid' not present"));

        order.setStatus(paidStatus);
        return orderEntityRepository.save(order);
    }

    public void checkAndUpdateOverdueOrders() {
        log.info("Checking for overdue orders...");
        try {
            LocalDateTime now = LocalDateTime.now();
            Status overdueStatus = getStatusByName("overdue");

            List<OrderEntity> orders = orderEntityRepository.findAll().stream()
                    .filter(o -> o.getReturnDate() != null &&
                               !o.getStatus().getName().equals("overdue") &&
                               o.getReturnDate().isBefore(now))
                    .toList();

            if (!orders.isEmpty()) {
                log.info("Found {} orders to mark as overdue", orders.size());
                for (OrderEntity order : orders) {
                    order.setStatus(overdueStatus);
                    orderEntityRepository.save(order);
                    log.info("Marked order {} as overdue", order.getId());
                }
                CacheUtils.evictAllAfterCommit(cacheManager, "orders");
            } else {
                log.info("No overdue orders found");
            }
        } catch (Exception ex) {
            log.error("Error while checking for overdue orders", ex);
        }
    }

}
