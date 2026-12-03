package com.prep.orchestra;

import com.prep.orchestra.api.data.repositories.JobRepository;
import jakarta.persistence.EntityManagerFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
public class JobOptimisticLockingTest {

    @Autowired
    JobRepository jobs;

    @Autowired
    EntityManagerFactory emf;

    @Test
    void secondWriterGetsOptimisticLockFailure() {

    }

}
