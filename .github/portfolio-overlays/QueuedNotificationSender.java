package hotelbooking.notifications.internal;

import hotelbooking.notifications.api.NotificationSender;
import hotelbooking.notifications.api.NotificationMessage;
import hotelbooking.notifications.api.NotificationBackpressureException;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.LongAdder;

/** P10 bounded worker queue. Never uses an unbounded executor queue. */
@Component("queuedNotificationSender")
public class QueuedNotificationSender implements NotificationSender, AutoCloseable {
    private static final Logger log = LoggerFactory.getLogger(QueuedNotificationSender.class);
    private final NotificationSender delegate;
    private final ThreadPoolExecutor executor;
    private final LongAdder accepted = new LongAdder();
    private final LongAdder rejected = new LongAdder();
    private final LongAdder failed = new LongAdder();

    public QueuedNotificationSender(@Qualifier("emailNotificationSender") NotificationSender delegate,
            @Value("${hotel.notifications.queue-capacity:100}") int capacity) {
        this.delegate = delegate;
        this.executor = new ThreadPoolExecutor(2, 2, 0, TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<>(Math.max(1, capacity)), r -> {
                    Thread t = new Thread(r, "hotel-notification-worker"); t.setDaemon(true); return t;
                }, new ThreadPoolExecutor.AbortPolicy());
    }
    @Override public void sendConfirmation(NotificationMessage reservation) {
        try {
            executor.execute(() -> { try { delegate.sendConfirmation(reservation); } catch (RuntimeException ex) { failed.increment(); log.error("Notification failed for {}", reservation.reservationId(), ex); } });
            accepted.increment();
        } catch (java.util.concurrent.RejectedExecutionException ex) {
            rejected.increment();
            throw new NotificationBackpressureException("Notification queue is full; retry delivery later", ex);
        }
    }
    public NotificationCounts counts() { return new NotificationCounts(accepted.sum(), rejected.sum(), failed.sum(), executor.getQueue().size(), executor.getActiveCount()); }
    @PreDestroy public void shutdown() {
        executor.shutdown();
        try { if (!executor.awaitTermination(20, TimeUnit.SECONDS)) executor.shutdownNow(); }
        catch (InterruptedException e) { executor.shutdownNow(); Thread.currentThread().interrupt(); }
    }
    @Override public void close() { shutdown(); }
    public record NotificationCounts(long accepted, long rejected, long failed, int queued, int active) { }
}
