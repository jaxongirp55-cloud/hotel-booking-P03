package hotelbooking.notifications;

import hotelbooking.notifications.api.NotificationBackpressureException;
import hotelbooking.notifications.api.NotificationMessage;
import hotelbooking.notifications.api.NotificationSender;
import hotelbooking.notifications.internal.QueuedNotificationSender;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BoundedQueueTest {
    private NotificationMessage message(String id) {
        return new NotificationMessage(id, "Maya", "maya@example.com", "R7",
                LocalDate.now(), LocalDate.now().plusDays(1));
    }

    @Test
    void workerAcceptsMessages() {
        var sender = new QueuedNotificationSender(m -> { }, 2);
        try {
            sender.sendConfirmation(message("1"));
            assertEquals(1, sender.counts().accepted());
        } finally {
            sender.shutdown();
        }
    }

    @Test
    void queueHasFiniteCapacityAndReportsBackpressure() throws Exception {
        // Two workers are deliberately blocked; one extra item fills the bounded queue.
        CountDownLatch started = new CountDownLatch(2);
        CountDownLatch release = new CountDownLatch(1);
        NotificationSender slow = m -> {
            started.countDown();
            try {
                release.await(3, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        };
        var sender = new QueuedNotificationSender(slow, 1);
        try {
            sender.sendConfirmation(message("1"));
            sender.sendConfirmation(message("2"));
            assertTrue(started.await(1, TimeUnit.SECONDS), "both worker threads should be busy");

            sender.sendConfirmation(message("3"));
            assertEquals(1, sender.counts().queued());
            assertThrows(NotificationBackpressureException.class,
                    () -> sender.sendConfirmation(message("4")));
            assertEquals(1, sender.counts().rejected());
        } finally {
            release.countDown();
            sender.shutdown();
        }
    }

    @Test
    void queueMetricsExposeAcceptedMessages() {
        var sender = new QueuedNotificationSender(m -> { }, 4);
        try {
            sender.sendConfirmation(message("1"));
            assertTrue(sender.counts().accepted() >= 1);
        } finally {
            sender.shutdown();
        }
    }
}
