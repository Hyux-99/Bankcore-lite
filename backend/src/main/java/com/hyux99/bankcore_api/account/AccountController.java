
package com.hyux99.bankcore_api.account;

import com.hyux99.bankcore_api.account.dto.AccountRequest;
import com.hyux99.bankcore_api.account.dto.AccountResponse;
import com.hyux99.bankcore_api.account.dto.AccountStatusRequest;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

import java.util.List;

@RestController
@RequestMapping("/api/accounts")
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @PostMapping
    public ResponseEntity<AccountResponse> createAccount(
            @Valid @RequestBody AccountRequest request) {

        AccountResponse account = accountService.createAccount(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(account);
    }

    @GetMapping
    public List<AccountResponse> getAllAccounts() {
        return accountService.getAllAccounts();
    }

    @GetMapping("/{id}")
    public ResponseEntity<AccountResponse> getAccountById(
            @PathVariable Long id) {

        AccountResponse account = accountService.getAccountById(id);

        return ResponseEntity.ok(account);
    }

    @GetMapping("/customer/{customerId}")
    public List<AccountResponse> getAccountsByCustomerId(
            @PathVariable Long customerId) {

        return accountService.getAccountsByCustomerId(customerId);
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<AccountResponse> updateAccountStatus(
            @PathVariable Long id,
            @Valid @RequestBody AccountStatusRequest request) {

        AccountResponse account = accountService.updateAccountStatus(id, request);

        return ResponseEntity.ok(account);
    }

    @PatchMapping("/{id}/deactivate")
    public ResponseEntity<AccountResponse> deactivateAccount(
            @PathVariable Long id) {

        AccountResponse account = accountService.deactivateAccount(id);

        return ResponseEntity.ok(account);
    }

    @PatchMapping("/{id}/activate")
    public ResponseEntity<AccountResponse> activateAccount(
            @PathVariable Long id) {

        AccountResponse account = accountService.activateAccount(id);

        return ResponseEntity.ok(account);
    }
}