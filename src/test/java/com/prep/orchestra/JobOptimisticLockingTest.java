package com.prep.orchestra;

import com.prep.orchestra.api.data.repositories.JobRepository;
import jakarta.persistence.EntityManagerFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

@SpringBootTest
public class JobOptimisticLockingTest {

    @Autowired
    JobRepository jobs;

    @Autowired
    EntityManagerFactory emf;

    @Autowired
    DataSource dataSource;

    private long insertJob() throws SQLException {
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

    @Test
    void secondWriterWithStaleVersion_fails() {

    }

}
