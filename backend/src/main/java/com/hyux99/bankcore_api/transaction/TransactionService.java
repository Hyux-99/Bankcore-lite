package com.hyux99.bankcore_api.transaction;

import com.hyux99.bankcore_api.transaction.dto.TransferRequest;
import com.hyux99.bankcore_api.account.Account;
import com.hyux99.bankcore_api.account.AccountRepository;
import com.hyux99.bankcore_api.account.AccountStatus;
import com.hyux99.bankcore_api.exception.BusinessRuleException;
import com.hyux99.bankcore_api.exception.ResourceNotFoundException;
import com.hyux99.bankcore_api.transaction.dto.TransactionRequest;
import com.hyux99.bankcore_api.transaction.dto.TransactionResponse;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.List;

@Service
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final AccountRepository accountRepository;

    public TransactionService(
            TransactionRepository transactionRepository,
            AccountRepository accountRepository) {

        this.transactionRepository = transactionRepository;
        this.accountRepository = accountRepository;
    }

    private TransactionResponse toResponse(Transaction transaction) {

        return new TransactionResponse(
                transaction.getId(),
                transaction.getReference(),
                transaction.getAccount().getId(),
                transaction.getType(),
                transaction.getAmount(),
                transaction.getBalanceAfter(),
                transaction.getDescription(),
                transaction.getCreatedAt()
        );
    }

    @Transactional
    public TransactionResponse deposit(TransactionRequest request) {

        Account account = accountRepository.findByIdForUpdate(request.getAccountId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Account not found with id: " + request.getAccountId()
                ));

        if (account.getStatus() != AccountStatus.ACTIVE) {
            throw new BusinessRuleException("Account is inactive");
        }

        BigDecimal newBalance = account.getBalance().add(request.getAmount());

        account.setBalance(newBalance);

        accountRepository.save(account);

        Transaction transaction = new Transaction();

        transaction.setReference(UUID.randomUUID().toString());
        transaction.setAccount(account);
        transaction.setType(TransactionType.DEPOSIT);
        transaction.setAmount(request.getAmount());
        transaction.setBalanceAfter(newBalance);
        transaction.setDescription(request.getDescription());

        Transaction savedTransaction = transactionRepository.save(transaction);

        return toResponse(savedTransaction);
    }

    @Transactional
    public TransactionResponse withdraw(TransactionRequest request) {

        Account account = accountRepository.findByIdForUpdate(request.getAccountId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Account not found with id: " + request.getAccountId()
                ));

        if (account.getStatus() != AccountStatus.ACTIVE) {
            throw new BusinessRuleException("Account is inactive");
        }

        if (account.getBalance().compareTo(request.getAmount()) < 0) {
            throw new BusinessRuleException("Insufficient account balance");
        }

        BigDecimal newBalance = account.getBalance().subtract(request.getAmount());

        account.setBalance(newBalance);

        accountRepository.save(account);

        Transaction transaction = new Transaction();

        transaction.setReference(UUID.randomUUID().toString());
        transaction.setAccount(account);
        transaction.setType(TransactionType.WITHDRAWAL);
        transaction.setAmount(request.getAmount());
        transaction.setBalanceAfter(newBalance);
        transaction.setDescription(request.getDescription());

        Transaction savedTransaction = transactionRepository.save(transaction);

        return toResponse(savedTransaction);
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> getAccountTransactions(Long accountId) {

        if (!accountRepository.existsById(accountId)) {
            throw new ResourceNotFoundException(
                    "Account not found with id: " + accountId
            );
        }

        return transactionRepository
                .findByAccountIdOrderByCreatedAtDesc(accountId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public List<TransactionResponse> transfer(TransferRequest request) {

        Long sourceId = request.getSourceAccountId();
        Long destinationId = request.getDestinationAccountId();

        if (sourceId.equals(destinationId)) {
            throw new BusinessRuleException(
                    "Source and destination accounts must be different"
            );
        }

        // Bloqueamos las cuentas siempre en el mismo orden.
        // Esto ayuda a evitar interbloqueos entre transferencias simultáneas.
        Long firstId = Math.min(sourceId, destinationId);
        Long secondId = Math.max(sourceId, destinationId);

        Account firstAccount = accountRepository.findByIdForUpdate(firstId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Account not found with id: " + firstId
                ));

        Account secondAccount = accountRepository.findByIdForUpdate(secondId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Account not found with id: " + secondId
                ));

        Account sourceAccount = sourceId.equals(firstId)
                ? firstAccount : secondAccount;

        Account destinationAccount = destinationId.equals(firstId)
                ? firstAccount : secondAccount;

        if (sourceAccount.getStatus() != AccountStatus.ACTIVE ||
                destinationAccount.getStatus() != AccountStatus.ACTIVE) {

            throw new BusinessRuleException(
                    "Both accounts must be active"
            );
        }

        if (request.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessRuleException(
                    "Transfer amount must be greater than zero"
            );
        }

        if (sourceAccount.getBalance().compareTo(request.getAmount()) < 0) {
            throw new BusinessRuleException(
                    "Insufficient account balance"
            );
        }

        BigDecimal sourceNewBalance =
                sourceAccount.getBalance().subtract(request.getAmount());

        BigDecimal destinationNewBalance =
                destinationAccount.getBalance().add(request.getAmount());

        sourceAccount.setBalance(sourceNewBalance);
        destinationAccount.setBalance(destinationNewBalance);

        accountRepository.save(sourceAccount);
        accountRepository.save(destinationAccount);

        String reference = UUID.randomUUID().toString();

        Transaction outgoing = new Transaction();

        outgoing.setReference(reference);
        outgoing.setAccount(sourceAccount);
        outgoing.setType(TransactionType.TRANSFER_OUT);
        outgoing.setAmount(request.getAmount());
        outgoing.setBalanceAfter(sourceNewBalance);
        outgoing.setDescription(request.getDescription());

        Transaction incoming = new Transaction();

        incoming.setReference(reference);
        incoming.setAccount(destinationAccount);
        incoming.setType(TransactionType.TRANSFER_IN);
        incoming.setAmount(request.getAmount());
        incoming.setBalanceAfter(destinationNewBalance);
        incoming.setDescription(request.getDescription());

        Transaction savedOutgoing = transactionRepository.save(outgoing);
        Transaction savedIncoming = transactionRepository.save(incoming);

        return List.of(
                toResponse(savedOutgoing),
                toResponse(savedIncoming)
        );
    }
}
