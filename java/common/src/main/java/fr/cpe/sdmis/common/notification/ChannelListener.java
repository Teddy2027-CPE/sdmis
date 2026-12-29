package fr.cpe.sdmis.common.notification;

import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Duration;
import org.postgresql.PGConnection;

/**
 * Relit la base à chaque notification, et au moins une fois par période : une notification émise pendant une coupure
 * est perdue.
 */
public final class ChannelListener implements AutoCloseable {

    private static final Logger LOGGER = System.getLogger(ChannelListener.class.getName());

    private final String channel;
    private final ConnectionFactory connectionFactory;
    private final Runnable readDatabase;
    private final Duration period;
    private final Duration reconnectionDelay;
    private final Thread thread;

    private volatile boolean closed;
    private volatile Connection openConnection;

    public ChannelListener(
            String channel,
            ConnectionFactory connectionFactory,
            Runnable readDatabase,
            Duration period,
            Duration reconnectionDelay) {
        this.channel = channel;
        this.connectionFactory = connectionFactory;
        this.readDatabase = readDatabase;
        this.period = period;
        this.reconnectionDelay = reconnectionDelay;
        this.thread = new Thread(this::listenUntilClosed, "listen-" + channel);
    }

    public void start() {
        thread.start();
    }

    @Override
    public void close() throws InterruptedException {
        closed = true;
        thread.interrupt();
        closeQuietly(openConnection);
        thread.join(reconnectionDelay);
    }

    private void listenUntilClosed() {
        while (!closed) {
            try (Connection connection = connectionFactory.open()) {
                openConnection = connection;
                listen(connection);
            } catch (SQLException exception) {
                if (!closed) {
                    LOGGER.log(Level.WARNING, "Channel " + channel + " lost, reconnecting", exception);
                    waitBeforeReconnection();
                }
            }
        }
    }

    private void listen(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute("LISTEN " + channel);
            PGConnection notifications = connection.unwrap(PGConnection.class);
            while (!closed) {
                readSafely();
                notifications.getNotifications(Math.toIntExact(period.toMillis()));
                statement.execute("SELECT 1");
            }
        }
    }

    private void readSafely() {
        try {
            readDatabase.run();
        } catch (RuntimeException exception) {
            LOGGER.log(Level.ERROR, "Unable to process channel " + channel, exception);
        }
    }

    private void waitBeforeReconnection() {
        try {
            Thread.sleep(reconnectionDelay);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
    }

    private static void closeQuietly(Connection connection) {
        if (connection != null) {
            try {
                connection.close();
            } catch (SQLException exception) {
                LOGGER.log(Level.DEBUG, "Connection already closed", exception);
            }
        }
    }
}
