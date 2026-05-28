package cz.mendelu.boardow_backend.domain.inventory;

import cz.mendelu.boardow_backend.domain.order.BoardGameOrderRepository;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import org.springframework.stereotype.Service;

@Service
public class InventoryStockService {

    private final BoardGameOrderRepository boardGameOrderRepository;

    private static final java.util.List<String> ACTIVE_ORDER_STATUSES = java.util.List.of("created", "paid", "sent", "delivered", "overdue");

    public InventoryStockService(BoardGameOrderRepository boardGameOrderRepository) {
        this.boardGameOrderRepository = boardGameOrderRepository;
    }

    public int computeAvailableStock(InventoryRecord inv) {
        if (inv == null) return 0;
        if (inv.getBoardGame() == null) return inv.getQuantity() == null ? 0 : inv.getQuantity();
        Long bgId = inv.getBoardGame().getId();
        Integer active = boardGameOrderRepository.sumActiveQuantityByBoardGameId(bgId, ACTIVE_ORDER_STATUSES.stream().map(String::toLowerCase).toList());
        int qty = inv.getQuantity() == null ? 0 : inv.getQuantity();
        int borrowed = active == null ? 0 : active;
        return Math.max(0, qty - borrowed);
    }

    public Map<Long, Integer> computeAvailableStockForBoardGameIds(List<Long> ids) {
        Map<Long, Integer> result = new HashMap<>();
        if (ids == null || ids.isEmpty()) return result;
        List<Object[]> sums = boardGameOrderRepository.sumActiveQuantitiesByBoardGameIds(ids, ACTIVE_ORDER_STATUSES.stream().map(String::toLowerCase).toList());
        for (Object[] row : sums) {
            Long bgId = (Long) row[0];
            Number sum = (Number) row[1];
            result.put(bgId, sum == null ? 0 : sum.intValue());
        }
        return result;
    }
}
