package cz.mendelu.boardow_backend.domain.statistics;

import cz.mendelu.boardow_backend.domain.boardgame.BoardGame;
import cz.mendelu.boardow_backend.domain.inventory.InventoryRecord;
import cz.mendelu.boardow_backend.domain.order.BoardGameOrder;
import cz.mendelu.boardow_backend.domain.statistics.dto.BoardGameStatsDTO;
import cz.mendelu.boardow_backend.domain.statistics.dto.PeriodicReportDTO;
import cz.mendelu.boardow_backend.domain.statistics.dto.WarehouseStatsDTO;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.temporal.ChronoUnit;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class StatisticsCalculator {

    private StatisticsCalculator() {
    }

    /**
     * Endpoint 1 logic: Global bestsellers (top 10 of all time).
     * If there are no bestseller orders, falls back to inventory ranking.
     */
    public static List<BoardGameStatsDTO> calculateGlobalBestsellers(
            List<BoardGameOrder> orders,
            List<InventoryRecord> inventory
    ) {
        List<BoardGameStatsDTO> bestsellers = (orders == null ? List.<BoardGameOrder>of() : orders).stream()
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

        return (inventory == null ? List.<InventoryRecord>of() : inventory).stream()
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
     * Endpoint 2 logic: Warehouse real-time dashboard.
     */
    public static WarehouseStatsDTO calculateWarehouseStats(
            List<InventoryRecord> allInventory,
            List<BoardGameOrder> activeRentals
    ) {
        List<InventoryRecord> inventory = allInventory == null ? List.of() : allInventory;
        List<BoardGameOrder> rentals = activeRentals == null ? List.of() : activeRentals;

        long totalGamesCount = inventory.stream()
                .filter(inv -> inv.getBoardGame() != null)
                .map(inv -> inv.getBoardGame().getId())
                .distinct()
                .count();

        int totalInventoryCapacity = inventory.stream()
                .mapToInt(inv -> inv.getQuantity() == null ? 0 : inv.getQuantity())
                .sum();

        int currentlyRentedCount = rentals.stream()
                .mapToInt(order -> order.getQuantity() == null ? 0 : order.getQuantity())
                .sum();

        double rentedPercentage = totalInventoryCapacity > 0
                ? (double) currentlyRentedCount / totalInventoryCapacity * 100
                : 0;

        long outOfStockCount = inventory.stream()
                .filter(inv -> {
                    int capacity = inv.getQuantity() == null ? 0 : inv.getQuantity();
                    int rentedFromThisGame = rentals.stream()
                            .filter(order -> order.getBoardGame() != null && order.getBoardGame().getId().equals(inv.getBoardGame().getId()))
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
     * Endpoint 3 logic: Periodic report for business analytics.
     */
    public static PeriodicReportDTO calculatePeriodicReport(
            List<BoardGameOrder> periodOrders,
            List<InventoryRecord> allInventory
    ) {
        List<BoardGameOrder> orders = periodOrders == null ? List.of() : periodOrders;
        List<InventoryRecord> inventory = allInventory == null ? List.of() : allInventory;

        PeriodicReportPart1 part1 = calculatePeriodicReportPart1(orders, inventory);
        PeriodicReportPart2 part2 = calculatePeriodicReportPart2(orders);

        return new PeriodicReportDTO(
                part1.unrentedGames,
                part1.popularCategories,
                part2.periodBestsellers,
                part2.totalRevenue
        );
    }

    private record PeriodicReportPart1(
            List<BoardGameStatsDTO> unrentedGames,
            Map<String, Long> popularCategories
    ) {
    }

    private record PeriodicReportPart2(
            List<BoardGameStatsDTO> periodBestsellers,
            BigDecimal totalRevenue
    ) {
    }

    private static PeriodicReportPart1 calculatePeriodicReportPart1(
            List<BoardGameOrder> orders,
            List<InventoryRecord> inventory
    ) {
        Set<Long> rentedGameIds = orders.stream()
                .map(BoardGameOrder::getBoardGame)
                .filter(Objects::nonNull)
                .map(BoardGame::getId)
                .collect(Collectors.toSet());

        List<BoardGameStatsDTO> unrentedGames = inventory.stream()
                .filter(unrentedGame -> unrentedGame.getBoardGame() != null)
                .filter(unrentedGame -> !rentedGameIds.contains(unrentedGame.getBoardGame().getId()))
                .map(unrentedGame -> new BoardGameStatsDTO(
                        unrentedGame.getBoardGame().getId(),
                        unrentedGame.getBoardGame().getDetailsName(),
                        0
                ))
                .toList();

        Map<String, Long> popularCategories = orders.stream()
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

        return new PeriodicReportPart1(unrentedGames, popularCategories);
    }

    private static PeriodicReportPart2 calculatePeriodicReportPart2(List<BoardGameOrder> orders) {
        List<BoardGameStatsDTO> periodBestsellers = orders.stream()
                .filter(order -> order.getBoardGame() != null)
                .collect(Collectors.groupingBy(
                        BoardGameOrder::getBoardGame,
                        Collectors.summingInt(order -> order.getQuantity() == null ? 0 : order.getQuantity())
                ))
                .entrySet().stream()
                .sorted(Map.Entry.<BoardGame, Integer>comparingByValue().reversed())
                .map(entry -> new BoardGameStatsDTO(
                        entry.getKey().getId(),
                        entry.getKey().getDetailsName(),
                        entry.getValue()
                ))
                .toList();

        BigDecimal totalRevenue = orders.stream()
                .filter(order -> order.getOrder() != null &&
                        order.getOrder().getDate() != null &&
                        order.getOrder().getReturnDate() != null)
                .map(order -> {
                    LocalDate fromDate = order.getOrder().getDate().toLocalDate();
                    LocalDate toDate = order.getOrder().getReturnDate().toLocalDate();

                    long rentalDays = ChronoUnit.DAYS.between(fromDate, toDate) + 1;
                    if (rentalDays <= 0) rentalDays = 1;

                    BigDecimal quantity = BigDecimal.valueOf(order.getQuantity() == null ? 0 : order.getQuantity());
                    BigDecimal pricePerPiece = order.getPricePerPiece() == null ? BigDecimal.ZERO : order.getPricePerPiece();
                    return pricePerPiece.multiply(quantity).multiply(BigDecimal.valueOf(rentalDays));
                })
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new PeriodicReportPart2(periodBestsellers, totalRevenue);
    }
}

