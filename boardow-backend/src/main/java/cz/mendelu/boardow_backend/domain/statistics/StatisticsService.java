package cz.mendelu.boardow_backend.domain.statistics;

import cz.mendelu.boardow_backend.domain.inventory.InventoryRecord;
import cz.mendelu.boardow_backend.domain.inventory.InventoryRecordRepository;
import cz.mendelu.boardow_backend.domain.order.BoardGameOrder;
import cz.mendelu.boardow_backend.domain.order.BoardGameOrderRepository;
import cz.mendelu.boardow_backend.domain.statistics.dto.BoardGameStatsDTO;
import cz.mendelu.boardow_backend.domain.statistics.dto.PeriodicReportDTO;
import cz.mendelu.boardow_backend.domain.statistics.dto.WarehouseStatsDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class StatisticsService {

    private final BoardGameOrderRepository boardGameOrderRepository;
    private final InventoryRecordRepository inventoryRecordRepository;

    public List<BoardGameStatsDTO> getGlobalBestsellers() {
        List<BoardGameOrder> orders = boardGameOrderRepository.findAll();
        List<InventoryRecord> inventory = inventoryRecordRepository.findAll();
        List<BoardGameStatsDTO> result = StatisticsCalculator.calculateGlobalBestsellers(orders, inventory);
        return result;
    }

    public WarehouseStatsDTO getWarehouseStats() {
        List<InventoryRecord> allInventory = inventoryRecordRepository.findAll();
        List<BoardGameOrder> activeRentals = boardGameOrderRepository.findRentedOrders();

        return StatisticsCalculator.calculateWarehouseStats(allInventory, activeRentals);
    }

    public PeriodicReportDTO getPeriodicReport(LocalDateTime from, LocalDateTime to) {
        LocalDateTime endOfDay = to.with(java.time.LocalTime.MAX);
        List<BoardGameOrder> periodOrders = boardGameOrderRepository.findByOrder_DateBetween(from, endOfDay);
        List<InventoryRecord> allInventory = inventoryRecordRepository.findAll();

        return StatisticsCalculator.calculatePeriodicReport(periodOrders, allInventory);
    }
}

