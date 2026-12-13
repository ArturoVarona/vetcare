
package com.vetcare;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import org.junit.jupiter.api.Test;

import com.vetcare.config.TransactionManager;
import com.vetcare.exception.DataAccessException;

class TransactionManagerTest {

    private static class FakeConnection {

        boolean autoCommit = true;
        boolean closed;
        boolean failRollback;
        boolean failCommit;

        final List<String> events = new ArrayList<>();

        Connection create() {
            return (Connection) Proxy.newProxyInstance(
                    Connection.class.getClassLoader(),
                    new Class<?>[]{Connection.class},
                    (proxy, method, args) -> {

                        switch (method.getName()) {

                            case "getAutoCommit":
                                return autoCommit;

                            case "setAutoCommit":
                                autoCommit = (boolean) args[0];
                                events.add("autoCommit:" + autoCommit);
                                return null;

                            case "commit":
                                events.add("commit");

                                if (failCommit) {
                                    throw new SQLException(
                                            "Error simulado de commit");
                                }

                                return null;

                            case "rollback":
                                events.add("rollback");

                                if (failRollback) {
                                    throw new SQLException(
                                            "Error simulado de rollback");
                                }

                                return null;

                            case "close":
                                closed = true;
                                events.add("close");
                                return null;

                            case "isClosed":
                                return closed;

                            default:
                                throw new UnsupportedOperationException(
                                        method.getName());
                        }
                    });
        }
    }

    @Test
    void debeConfirmarTransaccionExitosa() {

        FakeConnection fake = new FakeConnection();

        TransactionManager manager =
                new TransactionManager(fake.create());

        String result = manager.execute(() -> "Correcto");

        assertEquals("Correcto", result);
        assertTrue(fake.autoCommit);
        assertFalse(fake.closed);

        assertEquals(
                List.of("autoCommit:false",
                        "commit",
                        "autoCommit:true"),
                fake.events);
    }

    @Test
    void debeRevertirTransaccionSiFallaOperacion() {

        FakeConnection fake = new FakeConnection();

        TransactionManager manager =
                new TransactionManager(fake.create());

        IllegalStateException original =
                new IllegalStateException("Error simulado");

        IllegalStateException error = assertThrows(
                IllegalStateException.class,
                () -> manager.execute(() -> {
                    throw original;
                }));

        assertSame(original, error);
        assertTrue(fake.autoCommit);

        assertEquals(
                List.of("autoCommit:false",
                        "rollback",
                        "autoCommit:true"),
                fake.events);
    }

    @Test
    void noDebeActivarAutoCommitSiFallaRollback() {

        FakeConnection fake = new FakeConnection();
        fake.failRollback = true;

        TransactionManager manager =
                new TransactionManager(fake.create());

        IllegalStateException error = assertThrows(
                IllegalStateException.class,
                () -> manager.execute(() -> {
                    throw new IllegalStateException("Error simulado");
                }));

        assertFalse(fake.autoCommit);
        assertTrue(fake.closed);
        assertEquals(1, error.getSuppressed().length);

        assertEquals(
                List.of("autoCommit:false",
                        "rollback",
                        "close"),
                fake.events);
    }

    @Test
    void debeRechazarUnaTransaccionActiva() {

        FakeConnection fake = new FakeConnection();
        fake.autoCommit = false;

        TransactionManager manager =
                new TransactionManager(fake.create());

        assertThrows(
                IllegalStateException.class,
                () -> manager.execute(() -> {
                    fail("No debe ejecutar la operación");
                    return null;
                }));

        assertFalse(fake.autoCommit);
        assertTrue(fake.events.isEmpty());
    }

    @Test
    void debeIntentarRollbackSiFallaCommit() {

        FakeConnection fake = new FakeConnection();
        fake.failCommit = true;

        TransactionManager manager =
                new TransactionManager(fake.create());

        assertThrows(
                DataAccessException.class,
                () -> manager.execute(() -> "Correcto"));

        assertTrue(fake.autoCommit);

        assertEquals(
                List.of("autoCommit:false",
                        "commit",
                        "rollback",
                        "autoCommit:true"),
                fake.events);
    }
}
