package cz.mendelu.boardow_backend.domain.statistics;

import cz.mendelu.boardow_backend.domain.statistics.dto.BoardGameStatsDTO;
import cz.mendelu.boardow_backend.domain.statistics.dto.PeriodicReportDTO;
import cz.mendelu.boardow_backend.domain.statistics.dto.WarehouseStatsDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/stats")
@Tag(name = "Statistics", description = "Business intelligence endpoints for analytics")
public class StatisticsController {

    private final StatisticsService statisticsService;
    private static final DateTimeFormatter ISO_FORMATTER = DateTimeFormatter.ISO_DATE_TIME;

    @GetMapping("/bestsellers")
    @Operation(
        summary = "Global bestsellers",
        description = "Returns top 10 most rented games of all time. Public endpoint for homepage display."
    )
    @ApiResponse(responseCode = "200", description = "Successfully retrieved bestsellers")
    public List<BoardGameStatsDTO> getBestsellers() {
        return statisticsService.getGlobalBestsellers();
    }

    @GetMapping("/warehouse")
    @Operation(
        summary = "Warehouse dashboard",
        description = "Real-time warehouse statistics including total inventory, rentals, and out-of-stock count. Admin access only."
    )
    @ApiResponse(responseCode = "200", description = "Successfully retrieved warehouse stats")
    public WarehouseStatsDTO getWarehouseStats() {
        return statisticsService.getWarehouseStats();
    }

    @GetMapping("/periodic-report")
    @Operation(
        summary = "Periodic business report",
        description = "Comprehensive analytics for a date range including unrented games, popular categories, period bestsellers, and revenue. Admin access only."
    )
    @ApiResponse(responseCode = "200", description = "Successfully retrieved periodic report")
    @ApiResponse(responseCode = "400", description = "Invalid date format")
    public PeriodicReportDTO getPeriodicReport(
            @Parameter(description = "Report start date (ISO-8601 format, e.g., 2026-01-01 or 2026-01-01T00:00:00)", required = true, example = "2026-01-01T00:00:00")
            @RequestParam String from,
            @Parameter(description = "Report end date (ISO-8601 format, e.g., 2026-05-31 or 2026-05-31T23:59:59)", required = true, example = "2026-05-31T23:59:59")
            @RequestParam String to

    ) {
        LocalDateTime fromDateTime = parseDateTime(from);
        LocalDateTime toDateTime = parseDateTime(to);
        System.out.println(fromDateTime + " - " + toDateTime);
        return statisticsService.getPeriodicReport(fromDateTime, toDateTime);
    }

    private LocalDateTime parseDateTime(String dateString) {
        try {
            // Accept both "yyyy-MM-dd" and full ISO "yyyy-MM-ddTHH:mm:ss"
            if (dateString != null && dateString.length() == 10) {
                // yyyy-MM-dd -> yyyy-MM-ddT00:00:00
                return LocalDateTime.parse(dateString + "T00:00:00", ISO_FORMATTER);
            }
            return LocalDateTime.parse(dateString, ISO_FORMATTER);
        } catch (Exception e) {
            throw new IllegalArgumentException("Invalid date format. Use ISO-8601: 2026-01-01 or 2026-01-01T00:00:00");
        }
    }

}
