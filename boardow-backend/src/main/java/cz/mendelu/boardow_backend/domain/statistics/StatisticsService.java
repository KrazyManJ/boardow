package cz.mendelu.boardow_backend.domain.statistics;

import cz.mendelu.boardow_backend.domain.boardgame.BoardGame;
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

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
@Service
@RequiredArgsConstructor
public class StatisticsService {

    private final BoardGameOrderRepository boardGameOrderRepository;
    private final InventoryRecordRepository inventoryRecordRepository;

    /**
     * Endpoint 1: Global bestsellers (top 10 of all time)
     * Aggregates all board game orders, groups by game, sums quantities, and returns top 10
     */
    public List<BoardGameStatsDTO> getGlobalBestsellers() {
        log.info("Fetching global bestsellers");
        List<BoardGameOrder> orders = boardGameOrderRepository.findAll();
        List<InventoryRecord> inventory = inventoryRecordRepository.findAll();
        List<BoardGameStatsDTO> result = StatisticsCalculator.calculateGlobalBestsellers(orders, inventory);
        if (!result.isEmpty()) {
            return result;
        }
        return result;
    }

    /**
     * Endpoint 2: Warehouse real-time dashboard
     * Returns current inventory state: total games, capacity, rentals, percentages
     */
    public WarehouseStatsDTO getWarehouseStats() {
        log.info("Calculating warehouse statistics");

        List<InventoryRecord> allInventory = inventoryRecordRepository.findAll();
        List<BoardGameOrder> activeRentals = boardGameOrderRepository.findUnreturnedOrders();

        return StatisticsCalculator.calculateWarehouseStats(allInventory, activeRentals);
    }

    /**
     * Endpoint 3: Periodic report for business analytics
     * Returns unrented games, popular categories, period bestsellers, and revenue for date range
     */
    public PeriodicReportDTO getPeriodicReport(LocalDateTime from, LocalDateTime to) {
        log.info("Generating periodic report from {} to {}", from, to);

        List<BoardGameOrder> periodOrders = boardGameOrderRepository.findByOrder_DateBetween(from, to);
        List<InventoryRecord> allInventory = inventoryRecordRepository.findAll();

        return StatisticsCalculator.calculatePeriodicReport(periodOrders, allInventory);
    }
}

