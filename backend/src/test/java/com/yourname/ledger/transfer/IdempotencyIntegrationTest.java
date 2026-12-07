package com.yourname.ledger.transfer;

import com.yourname.ledger.account.Account;
import com.yourname.ledger.account.AccountRepository;
import com.yourname.ledger.transfer.dto.CreateTransferRequest;
import com.yourname.ledger.user.Role;
import com.yourname.ledger.user.User;
import com.yourname.ledger.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Testcontainers
class IdempotencyIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    @Autowired TransferService transferService;
    @Autowired UserRepository userRepo;
    @Autowired AccountRepository accountRepo;

    UUID userId, sourceId, destId;

    @BeforeEach
    void setup() {
        userId = UUID.randomUUID();
        User u = userRepo.save(new User(userId, "u-" + userId, "$2a$10$abcdefghijklmnopqrstuv", Role.USER));
        Account src = new Account(UUID.randomUUID(), u, "INR");
        src.credit(100_000);
        accountRepo.save(src);
        Account dst = new Account(UUID.randomUUID(), u, "INR");
        accountRepo.save(dst);
        sourceId = src.getId();
        destId = dst.getId();
    }

    @Test
    void sameKeySameBodyReturnsSameTransfer() {
        String key = UUID.randomUUID().toString();
        var req = new CreateTransferRequest(sourceId, destId, 1000);

        var first  = transferService.createIdempotent(userId, key, req);
        var second = transferService.createIdempotent(userId, key, req);

        assertThat(second.id()).isEqualTo(first.id());
        assertThat(accountRepo.findById(destId).orElseThrow().getBalanceMinor()).isEqualTo(1000);
    }
}