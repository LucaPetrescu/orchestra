package com.prep.orchestra;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
public class IsolationLevelTest {

    @Autowired
    DataSource dataSource;

    private long insertJob() throws SQLException{
        String sql = """
            insert into jobs (type, payload, status)
            values ('SLEEP', '{}'::jsonb, 'PENDING')
            returning id
            """;

        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            rs.next();
            return rs.getLong(1);
        }

    }

    private String readStatus(Connection c, long id) throws SQLException {
        String sql = """
                select status from jobs where id = ?
                """;

        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getString(1);
            }
        }
    }

    private void updateStatus(Connection c, long id, String status) throws SQLException {

        String sql = """
                update jobs set status = ?, updated_at = now() where id = ?
                """;

        try (PreparedStatement ps = c.prepareStatement(
                sql)) {
            ps.setString(1, status);
            ps.setLong(2, id);
            ps.executeUpdate();
        }
    }

    @Test
    void readCommitted_allowsLostUpdate() throws Exception {
        long id = insertJob();

        try(Connection a = dataSource.getConnection();
            Connection b = dataSource.getConnection()) {

            a.setAutoCommit(false);
            b.setAutoCommit(false);
            a.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            b.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);

            assertEquals("PENDING", readStatus(a, id));   // A's snapshot
            assertEquals("PENDING", readStatus(b, id));   // B's snapshot

            updateStatus(a, id, "RUNNING");               // A writes
            a.commit();

            updateStatus(b, id, "SUCCEEDED");             // B writes from the stale read
            b.commit();
        }

        try(Connection c = dataSource.getConnection()) {
            assertEquals("SUCCEEDED", readStatus(c, id));
        }

        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("delete from jobs where id = ?")) {
            ps.setLong(1, id);
            ps.executeUpdate();
        }
    }

    @Test
    void repeatableRead_refuseUpdate() throws Exception {
        long id = insertJob();

        try(Connection a = dataSource.getConnection();
            Connection b = dataSource.getConnection()) {

            a.setAutoCommit(false);
            b.setAutoCommit(false);
            a.setTransactionIsolation(Connection.TRANSACTION_REPEATABLE_READ);
            b.setTransactionIsolation(Connection.TRANSACTION_REPEATABLE_READ);

            assertEquals("PENDING", readStatus(a, id));   // A's snapshot
            assertEquals("PENDING", readStatus(b, id));   // B's snapshot

            updateStatus(a, id, "RUNNING");               // A writes
            a.commit();

            SQLException ex = assertThrows(SQLException.class, () -> {
                updateStatus(b, id, "SUCCEEDED");
                b.commit();
            });

            assertTrue(ex.getMessage().contains("could not serialize access"),
                    () -> "unexpected error: " + ex.getMessage());
            b.rollback();
        }

        try(Connection c = dataSource.getConnection()) {
            assertEquals("RUNNING", readStatus(c, id));
        }

        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("delete from jobs where id = ?")) {
            ps.setLong(1, id);
            ps.executeUpdate();
        }
    }

}
