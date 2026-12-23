
package com.hyux99.bankcore_api.account;

import com.hyux99.bankcore_api.account.dto.AccountRequest;
import com.hyux99.bankcore_api.account.dto.AccountResponse;
import com.hyux99.bankcore_api.account.dto.AccountStatusRequest;
import com.hyux99.bankcore_api.customer.Customer;
import com.hyux99.bankcore_api.customer.CustomerRepository;
import com.hyux99.bankcore_api.exception.ResourceNotFoundException;
import java.util.UUID;


import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
public class AccountService {

    private final AccountRepository accountRepository;
    private final CustomerRepository customerRepository;

    public AccountService(
            AccountRepository accountRepository,
            CustomerRepository customerRepository) {

        this.accountRepository = accountRepository;
        this.customerRepository = customerRepository;
    }

    private AccountResponse toResponse(Account account) {
        return new AccountResponse(
                account.getId(),
                account.getAccountNumber(),
                account.getAccountType().name(),
                account.getBalance(),
                account.getStatus().name(),
                account.getCustomer().getId()
        );
    }

    public AccountResponse createAccount(AccountRequest request) {

        Customer customer = customerRepository.findById(request.getCustomerId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Customer not found with id: " + request.getCustomerId()
                ));

        String accountNumber = generateAccountNumber();

        Account account = new Account();

        account.setAccountNumber(accountNumber);
        account.setAccountType(
                AccountType.valueOf(request.getAccountType())
        );
        account.setBalance(BigDecimal.ZERO);
        account.setStatus(AccountStatus.ACTIVE);
        account.setCustomer(customer);

        Account savedAccount = accountRepository.save(account);

        return toResponse(savedAccount);
    }

   
    private String generateAccountNumber() {

        String accountNumber;

        do {
            String uniqueId = UUID.randomUUID()
                    .toString()
                    .replace("-", "");

            accountNumber = "100" + uniqueId.substring(0, 13);

        } while (accountRepository.existsByAccountNumber(accountNumber));

        return accountNumber;
    }


    public List<AccountResponse> getAllAccounts() {
        return accountRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public AccountResponse getAccountById(Long id) {
        Account account = accountRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Account not found with id: " + id
                ));

        return toResponse(account);
    }

    public AccountResponse updateAccountStatus(
            Long id,
            AccountStatusRequest request) {

        Account account = accountRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Account not found with id: " + id
                ));

        AccountStatus newStatus = AccountStatus.valueOf(
                request.getStatus()
        );

        account.setStatus(newStatus);

        Account updatedAccount = accountRepository.save(account);

        return toResponse(updatedAccount);
    }

    public List<AccountResponse> getAccountsByCustomerId(Long customerId) {

        if (!customerRepository.existsById(customerId)) {
            throw new ResourceNotFoundException(
                    "Customer not found with id: " + customerId
            );
        }

        return accountRepository.findByCustomerId(customerId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

        public AccountResponse deactivateAccount(Long id) {

        Account account = accountRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Account not found with id: " + id
                ));

        account.setStatus(AccountStatus.INACTIVE);

        Account updatedAccount = accountRepository.save(account);

        return toResponse(updatedAccount);
        }

        public AccountResponse activateAccount(Long id) {

        Account account = accountRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Account not found with id: " + id
                ));

        account.setStatus(AccountStatus.ACTIVE);

        Account updatedAccount = accountRepository.save(account);

        return toResponse(updatedAccount);
        }
}

