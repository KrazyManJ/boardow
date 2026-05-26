package cz.mendelu.boardow_backend.ratelimit;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.Refill;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

@Service
public class RateLimitService {

    // Cache to hold IP addresses as keys and their respective Buckets as values
    private final Cache<String, Bucket> cache = Caffeine.newBuilder()
            .expireAfterAccess(10, TimeUnit.MINUTES) // Automatically clear inactive IPs
            .build();

    public Bucket resolveBucket(String ipAddress) {
        return cache.get(ipAddress, key -> createNewBucket());
    }

    private Bucket createNewBucket() {
        // Define a rule: Max 50 requests capacity, refilling 50 tokens every 1 minute
        Refill refill = Refill.greedy(50, Duration.ofMinutes(1));
        Bandwidth limit = Bandwidth.classic(50, refill);

        return Bucket.builder()
                .addLimit(limit)
                .build();
    }
}
