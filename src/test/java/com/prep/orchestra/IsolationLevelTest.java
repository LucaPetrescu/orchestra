package com.prep.orchestra;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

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

}
