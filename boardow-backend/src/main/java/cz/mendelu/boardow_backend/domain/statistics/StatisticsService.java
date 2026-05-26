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

        List<BoardGameStatsDTO> bestsellers = boardGameOrderRepository.findAll().stream()
                .filter(order -> order.getBoardGame() != null)
                .collect(Collectors.groupingBy(
                        BoardGameOrder::getBoardGame,
                        Collectors.summingInt(order -> order.getQuantity() == null ? 0 : order.getQuantity())
                ))
                .entrySet().stream()
                .sorted(Map.Entry.<BoardGame, Integer>comparingByValue().reversed())
                .limit(10)
                .map(entry -> new BoardGameStatsDTO(
                        entry.getKey().getId(),
                        entry.getKey().getDetailsName(),
                        entry.getValue()
                ))
                .toList();

        if (!bestsellers.isEmpty()) {
            return bestsellers;
        }

        log.info("No bestseller orders found, falling back to inventory ranking");
        return inventoryRecordRepository.findAll().stream()
                .filter(inventoryRecord -> inventoryRecord.getBoardGame() != null)
                .collect(Collectors.groupingBy(
                        InventoryRecord::getBoardGame,
                        Collectors.summingInt(inventoryRecord -> inventoryRecord.getQuantity() == null ? 0 : inventoryRecord.getQuantity())
                ))
                .entrySet().stream()
                .sorted(Map.Entry.<BoardGame, Integer>comparingByValue().reversed())
                .limit(10)
                .map(entry -> new BoardGameStatsDTO(
                        entry.getKey().getId(),
                        entry.getKey().getDetailsName(),
                        0
                ))
                .toList();
    }

    /**
     * Endpoint 2: Warehouse real-time dashboard
     * Returns current inventory state: total games, capacity, rentals, percentages
     */
    public WarehouseStatsDTO getWarehouseStats() {
        log.info("Calculating warehouse statistics");

        // Get all inventory and active rentals
        List<InventoryRecord> allInventory = inventoryRecordRepository.findAll();
        List<BoardGameOrder> activeRentals = boardGameOrderRepository.findUnreturnedOrders();

        // Total games count (distinct board games in inventory)
        long totalGamesCount = allInventory.stream()
                .filter(allInventoryRecord -> allInventoryRecord.getBoardGame() != null)
                .map(allInventoryRecord -> allInventoryRecord.getBoardGame().getId())
                .distinct()
                .count();

        // Total inventory capacity (sum of all quantities)
        int totalInventoryCapacity = allInventory.stream()
                .mapToInt(allInventoryRecord -> allInventoryRecord.getQuantity() == null ? 0 : allInventoryRecord.getQuantity())
                .sum();

        // Currently rented count (sum of active rental quantities)
        int currentlyRentedCount = activeRentals.stream()
                .mapToInt(order -> order.getQuantity() == null ? 0 : order.getQuantity())
                .sum();

        // Rented percentage
        double rentedPercentage = totalInventoryCapacity > 0
                ? (double) currentlyRentedCount / totalInventoryCapacity * 100
                : 0;

        // Out of stock count (games where available = 0)
        long outOfStockCount = allInventory.stream()
                .filter(allInventoryRecord -> {
                    int capacity = allInventoryRecord.getQuantity() == null ? 0 : allInventoryRecord.getQuantity();
                    // Check how many are rented from this game
                    int rentedFromThisGame = activeRentals.stream()
                            .filter(order -> order.getBoardGame() != null && 
                                   order.getBoardGame().getId().equals(allInventoryRecord.getBoardGame().getId()))
                            .mapToInt(order -> order.getQuantity() == null ? 0 : order.getQuantity())
                            .sum();
                    return capacity <= rentedFromThisGame;
                })
                .count();

        return new WarehouseStatsDTO(
                totalGamesCount,
                totalInventoryCapacity,
                currentlyRentedCount,
                BigDecimal.valueOf(rentedPercentage).setScale(2, RoundingMode.HALF_UP),
                outOfStockCount
        );
    }

    /**
     * Endpoint 3: Periodic report for business analytics
     * Returns unrented games, popular categories, period bestsellers, and revenue for date range
     */
    public PeriodicReportDTO getPeriodicReport(LocalDateTime from, LocalDateTime to) {
        log.info("Generating periodic report from {} to {}", from, to);

        // Get all orders in the period
        List<BoardGameOrder> periodOrders = boardGameOrderRepository.findByOrder_DateBetween(from, to);
        
        // Get all inventory for comparison
        List<InventoryRecord> allInventory = inventoryRecordRepository.findAll();

        // 1. Unrented games (ležáky) - games not in any order during this period
        Set<Long> rentedGameIds = periodOrders.stream()
                .map(BoardGameOrder::getBoardGame)
                .filter(Objects::nonNull)
                .map(BoardGame::getId)
                .collect(Collectors.toSet());

        List<BoardGameStatsDTO> unrentedGames = allInventory.stream()
                .filter(unrentedGame -> unrentedGame.getBoardGame() != null)
                .filter(unrentedGame -> !rentedGameIds.contains(unrentedGame.getBoardGame().getId()))
                .map(unrentedGame -> new BoardGameStatsDTO(
                        unrentedGame.getBoardGame().getId(),
                        unrentedGame.getBoardGame().getDetailsName(),
                        0  // 0 rentals in this period
                ))
                .toList();

        // 2. Popular categories - split categories and count occurrences
        Map<String, Long> popularCategories = periodOrders.stream()
                .map(BoardGameOrder::getBoardGame)
                .filter(Objects::nonNull)
                .map(BoardGame::getAttributesBoardgameCategory)
                .filter(categories -> categories != null && !categories.isBlank())
                .flatMap(categoryString -> Stream.of(categoryString.split(",")))
                .map(String::trim)
                .filter(category -> !category.isBlank())
                .collect(Collectors.groupingBy(
                        category -> category,
                        Collectors.counting()
                ));

        // 3. Period bestsellers - group by game and sum quantities
        List<BoardGameStatsDTO> periodBestsellers = periodOrders.stream()
                .filter(order -> order.getBoardGame() != null)
                .collect(Collectors.groupingBy(
                        BoardGameOrder::getBoardGame,
                        Collectors.summingInt(order -> order.getQuantity() == null ? 0 : order.getQuantity())
                ))
                .entrySet().stream()
                .sorted(Map.Entry.<cz.mendelu.boardow_backend.domain.boardgame.BoardGame, Integer>comparingByValue().reversed())
                .map(entry -> new BoardGameStatsDTO(
                        entry.getKey().getId(),
                        entry.getKey().getDetailsName(),
                        entry.getValue()
                ))
                .toList();

        // 4. Total revenue - calculate rental days * price * quantity
        BigDecimal totalRevenue = periodOrders.stream()
                .filter(order -> order.getOrder() != null && 
                       order.getOrder().getDate() != null && 
                       order.getOrder().getReturnDate() != null)
                .map(order -> {
                    long rentalDays = ChronoUnit.DAYS.between(
                            order.getOrder().getDate().toLocalDate(),
                            order.getOrder().getReturnDate().toLocalDate()
                    ) + 1;
                    if (rentalDays <= 0) rentalDays = 1;

                    BigDecimal quantity = BigDecimal.valueOf(order.getQuantity() == null ? 0 : order.getQuantity());
                    BigDecimal pricePerPiece = order.getPricePerPiece() == null ? BigDecimal.ZERO : order.getPricePerPiece();
                    return pricePerPiece.multiply(quantity).multiply(BigDecimal.valueOf(rentalDays));
                })
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new PeriodicReportDTO(unrentedGames, popularCategories, periodBestsellers, totalRevenue);
    }
}
