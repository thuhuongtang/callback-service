package com.huong.callbackservice.repository;

import com.huong.callbackservice.domain.Payment;
import com.huong.callbackservice.domain.PaymentMethod;
import com.huong.callbackservice.domain.PaymentStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;

import java.math.BigDecimal;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE) // don't swap in H2
@Testcontainers
@ActiveProfiles("test")
public class PaymentRepositoryIT {
    @Container
    @ServiceConnection
    static MySQLContainer mySQLContainer=new MySQLContainer("mysql:8.4");

    @Autowired
    PaymentRepository repository;

    private static final String HASH = "c087f5ada3c2f009a11e15d1412db748f38e0596706d67479fc6b1a02a7133ff";

    @Test
    void saveAndReadPayment(){
        Payment newPayment = newPayment("key-123");
        Payment saved=repository.saveAndFlush(newPayment);
        assertThat(repository.findById(saved.getId()))
                .isPresent()
                .get()
                .extracting(Payment::getStatus)
                .isEqualTo(PaymentStatus.PENDING);
    }

    @Test
    void rejectDuplicateIdempotencyKey(){
        repository.saveAndFlush(newPayment("same-key"));
        assertThatThrownBy(()-> repository.saveAndFlush(newPayment("same-key")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private Payment newPayment(String idempotencyKey) {
        return Payment.pending("u123", new BigDecimal("50.5"), "EUR", PaymentMethod.CARD,
                idempotencyKey, HASH);
    }
}
