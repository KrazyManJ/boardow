package cz.mendelu.boardow_backend.domain.order;

import cz.mendelu.boardow_backend.domain.inventory.InventoryRecord;
import cz.mendelu.boardow_backend.domain.inventory.InventoryRecordRepository;
import cz.mendelu.boardow_backend.domain.order.dto.CreateOrderRequest;
import cz.mendelu.boardow_backend.domain.order.dto.CreateOrderResponse;
import cz.mendelu.boardow_backend.domain.order.dto.UpdateStatusRequest;
import cz.mendelu.boardow_backend.domain.user.UserAccount;
import cz.mendelu.boardow_backend.domain.user.UserAccountRepository;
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

@Service
@Transactional
@RequiredArgsConstructor
public class OrderEntityService {

    private final OrderEntityRepository orderEntityRepository;
    private final StatusRepository statusRepository;
    private final BoardGameOrderRepository boardGameOrderRepository;
    private final InventoryRecordRepository inventoryRecordRepository;
    private final UserAccountRepository userAccountRepository;

    public CreateOrderResponse createOrder(CreateOrderRequest request, String username) {
        UserAccount user = findUserByUsername(username);
        Status createdStatus = getStatusByName("created");

        OrderEntity order = buildAndSaveOrder(request, user, createdStatus);

        for (var item : request.getItems()) {
            processOrderItem(order, item.getBoardGameId(), item.getQuantity());
        }

        return new CreateOrderResponse(order.getId());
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
            order.setReturnDate(LocalDateTime.parse(request.getReturnDate()));
        }
        order.setStatus(status);
        order.setUser(user);
        return orderEntityRepository.save(order);
    }

    private void processOrderItem(OrderEntity order, Long boardGameId, Integer qty) {
        InventoryRecord inv = inventoryRecordRepository.findByBoardGame_Id(boardGameId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "No inventory for board game " + boardGameId));

        int borrowedQuantity = calculateBorrowedQuantity(boardGameId);
        int availableQuantity = inv.getQuantity() - borrowedQuantity;

        if (availableQuantity < qty) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Insufficient availability for board game " + boardGameId +
                    ". Available: " + availableQuantity + ", Requested: " + qty);
        }

        saveBoardGameOrder(order, inv, qty);
    }

    private int calculateBorrowedQuantity(Long boardGameId) {
        return boardGameOrderRepository.findUnreturnedOrdersByBoardGameId(boardGameId)
                .stream()
                .mapToInt(BoardGameOrder::getQuantity)
                .sum();
    }

    private void saveBoardGameOrder(OrderEntity order, InventoryRecord inv, Integer qty) {
        BoardGameOrder bgo = new BoardGameOrder();
        BoardGameOrderId id = new BoardGameOrderId();
        id.setBoardGameId(inv.getBoardGame().getId());
        id.setOrderId(order.getId());
        bgo.setId(id);
        bgo.setBoardGame(inv.getBoardGame());
        bgo.setOrder(order);
        bgo.setPricePerPiece(inv.getPricePerPiecePerDay());
        bgo.setQuantity(qty);
        boardGameOrderRepository.save(bgo);
    }

    public List<OrderEntity> getOrdersForUser(String username) {
        UserAccount user = userAccountRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "User not found: " + username));
        return orderEntityRepository.findByUser_Id(user.getId());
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
        return orderEntityRepository.save(order);
    }

    @Cacheable("statuses")
    public List<Status> getStatuses() {
        return StreamSupport.stream(statusRepository.findAll().spliterator(), false).toList();
    }

    public List<OrderEntity> getOverdueOrders() {
        return orderEntityRepository.findByStatus_Name("overdue");
    }

}
