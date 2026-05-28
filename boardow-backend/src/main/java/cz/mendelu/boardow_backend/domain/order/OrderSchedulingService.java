package cz.mendelu.boardow_backend.domain.order;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
@RequiredArgsConstructor
public class OrderSchedulingService {

    private static final Logger log = LoggerFactory.getLogger(OrderSchedulingService.class);

    private final OrderEntityService orderEntityService;

    /**
     * Scheduled task that runs daily at midnight to check for overdue orders
     * and update their status to "overdue"
     *
     * Cron expression: 0 0 0 * * *
     * - 0: seconds (0)
     * - 0: minutes (0)
     * - 0: hours (0 = midnight)
     * - *: day of month (any)
     * - *: month (any)
     * - *: day of week (any)
     */
    @Scheduled(cron = "0 0 0 * * *")
    public void checkOverdueOrdersDaily() {
        log.info("Starting daily overdue order check scheduled task");
        orderEntityService.checkAndUpdateOverdueOrders();
        log.info("Completed daily overdue order check scheduled task");
    }
}

