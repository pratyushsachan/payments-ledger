package com.yourname.ledger.account;

import com.yourname.ledger.account.dto.AccountResponse;
import com.yourname.ledger.account.dto.CreateAccountRequest;
import com.yourname.ledger.user.User;
import com.yourname.ledger.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
public class AccountService {

    private final AccountRepository accountRepository;
    private final UserRepository userRepository;

    public AccountService(AccountRepository accountRepository, UserRepository userRepository) {
        this.accountRepository = accountRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public AccountResponse create(UUID ownerId, CreateAccountRequest req) {
        User owner = userRepository.findById(ownerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "unknown user"));
        Account account = new Account(UUID.randomUUID(), owner, req.currency());
        accountRepository.save(account);
        return AccountResponse.from(account);
    }

    @Transactional(readOnly = true)
    public List<AccountResponse> listMine(UUID ownerId) {
        return accountRepository.findByOwnerIdOrderByCreatedAtDesc(ownerId)
                .stream().map(AccountResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public AccountResponse get(UUID ownerId, UUID accountId) {
        Account account = accountRepository.findByIdAndOwnerId(accountId, ownerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "account not found"));
        return AccountResponse.from(account);
    }
}