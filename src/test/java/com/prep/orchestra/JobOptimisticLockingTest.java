package com.prep.orchestra;

import com.prep.orchestra.api.data.entities.Job;
import com.prep.orchestra.api.data.enums.JobStatus;
import com.prep.orchestra.api.data.repositories.JobRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.OptimisticLockException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertThrows;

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
    void secondWriterWithStaleVersion_fails() throws SQLException {
        long id = insertJob();
        try {
            // Writer A: loads the job (version 0).
            Job first = jobs.findById(id).orElseThrow();

            // Writer B: separate persistence context, same version 0.
            EntityManager second = emf.createEntityManager();
            try {
                second.getTransaction().begin();
                Job stale = second.find(Job.class, id);

                // A commits: version 0 -> 1.
                first.transitionTo(JobStatus.RUNNING);
                jobs.saveAndFlush(first);

                // B still holds version 0: flush must be rejected.
                stale.transitionTo(JobStatus.SUCCEEDED);
                assertThrows(OptimisticLockException.class, () -> {
                    second.merge(stale);
                    second.flush();
                });
            } finally {
                if (second.getTransaction().isActive()) {
                    second.getTransaction().rollback();
                }
                second.close();
            }
        } finally {
            jobs.deleteById(id);
        }
    }

}
