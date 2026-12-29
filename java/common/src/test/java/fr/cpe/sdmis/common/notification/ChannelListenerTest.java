package fr.cpe.sdmis.common.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Duration;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.postgresql.PGConnection;
import org.postgresql.PGNotification;

class ChannelListenerTest {

    private static final Duration PERIOD = Duration.ofSeconds(30);
    private static final Duration RECONNECTION_DELAY = Duration.ofMillis(10);

    private final Semaphore notifications = new Semaphore(0);
    private final Semaphore reads = new Semaphore(0);
    private final Connection connection = mock(Connection.class);

    @BeforeEach
    void connect() throws SQLException {
        PGConnection postgresConnection = mock(PGConnection.class);
        when(connection.createStatement()).thenReturn(mock(Statement.class));
        when(connection.unwrap(PGConnection.class)).thenReturn(postgresConnection);
        when(postgresConnection.getNotifications(anyInt())).thenAnswer(invocation -> {
            try {
                notifications.acquire();
            } catch (InterruptedException exception) {
                throw new SQLException(exception);
            }
            return new PGNotification[0];
        });
    }

    @Test
    void readsAtStartupThenAfterEachNotification() throws Exception {
        try (ChannelListener listener = listenerOn(() -> connection, reads::release)) {
            listener.start();
            assertRead();
            assertThat(reads.tryAcquire(100, TimeUnit.MILLISECONDS)).isFalse();

            notifications.release();
            assertRead();
        }
    }

    @Test
    void reconnectsAfterAFailure() throws Exception {
        AtomicInteger attempts = new AtomicInteger();
        ConnectionFactory failingOnce = () -> {
            if (attempts.incrementAndGet() == 1) {
                throw new SQLException("Database unavailable");
            }
            return connection;
        };

        try (ChannelListener listener = listenerOn(failingOnce, reads::release)) {
            listener.start();
            assertRead();
        }
    }

    @Test
    void survivesAFailedRead() throws Exception {
        Runnable failingRead = () -> {
            reads.release();
            throw new IllegalStateException("Read failure");
        };

        try (ChannelListener listener = listenerOn(() -> connection, failingRead)) {
            listener.start();
            assertRead();
            notifications.release();
            assertRead();
        }
    }

    private ChannelListener listenerOn(ConnectionFactory connectionFactory, Runnable readDatabase) {
        return new ChannelListener("test_channel", connectionFactory, readDatabase, PERIOD, RECONNECTION_DELAY);
    }

    private void assertRead() throws InterruptedException {
        assertThat(reads.tryAcquire(5, TimeUnit.SECONDS)).isTrue();
    }
}
