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
import cz.mendelu.boardow_backend.domain.statistics.dto.CategoryStatsDTO;

import java.util.stream.Stream;

public final class StatisticsCalculator {

    private StatisticsCalculator() {
    }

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

    public static PeriodicReportDTO calculatePeriodicReport(
            List<BoardGameOrder> periodOrders,
            List<InventoryRecord> allInventory
    ) {
        List<BoardGameOrder> orders = periodOrders == null ? List.of() : periodOrders;
        List<InventoryRecord> inventory = allInventory == null ? List.of() : allInventory;

        Map<Long, Integer> rentalCountsByGameId = calculateRentalCountsByGameId(orders);

        List<BoardGameStatsDTO> unrentedGames = calculateUnrentedGames(inventory, rentalCountsByGameId);
        List<CategoryStatsDTO> popularCategories = calculatePopularCategories(orders);

        List<BoardGameStatsDTO> periodBestsellers = calculatePeriodicBestsellers(orders);
        BigDecimal totalRevenue = calculateTotalRevenue(orders);

        return new PeriodicReportDTO(
                unrentedGames,
                popularCategories,
                periodBestsellers,
                totalRevenue
        );

    }

    private static Map<Long, Integer> calculateRentalCountsByGameId(List<BoardGameOrder> orders) {
        if (orders == null) {
            return Map.of();
        }

        return orders.stream()
                .filter(order -> order.getBoardGame() != null)
                .collect(Collectors.groupingBy(
                        order -> order.getBoardGame().getId(),
                        Collectors.summingInt(order -> order.getQuantity() == null ? 0 : order.getQuantity())
                ));
    }

    private static List<BoardGameStatsDTO> calculateUnrentedGames(
            List<InventoryRecord> inventory,
            Map<Long, Integer> rentalCountsByGameId
    ) {
        Map<Long, Integer> safeCounts = rentalCountsByGameId == null ? Map.of() : rentalCountsByGameId;

        return (inventory == null ? List.<InventoryRecord>of() : inventory).stream()
                .filter(inv -> inv.getBoardGame() != null)
                .filter(inv -> safeCounts.getOrDefault(inv.getBoardGame().getId(), 0) == 0)
                .map(inv -> new BoardGameStatsDTO(
                        inv.getBoardGame().getId(),
                        inv.getBoardGame().getDetailsName(),
                        0
                ))
                .toList();
    }


    private static List<CategoryStatsDTO> calculatePopularCategories(List<BoardGameOrder> orders) {
        Map<String, Long> counts = orders.stream()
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

        return counts.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .map(e -> new CategoryStatsDTO(e.getKey(), e.getValue()))
                .toList();
    }


    private static List<BoardGameStatsDTO> calculatePeriodicBestsellers(List<BoardGameOrder> orders) {
        return orders.stream()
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
    }

    private static BigDecimal calculateTotalRevenue(List<BoardGameOrder> orders) {
        return orders.stream()
                .filter(order -> order.getOrder() != null)
                .filter(order -> order.getOrder().getStatus() != null)
                .filter(order -> order.getOrder().getDate() != null)
                .filter(order -> {
                    try {
                        long statusId = order.getOrder().getStatus().getId();
                        return statusId == 2L || statusId == 3L || statusId == 4L || statusId == 7L || statusId == 6L;
                    } catch (Exception e) {
                        return false;
                    }
                })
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
    }
}

