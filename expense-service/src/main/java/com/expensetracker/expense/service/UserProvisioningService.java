package com.expensetracker.expense.service;

import com.expensetracker.expense.entity.User;
import com.expensetracker.expense.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class UserProvisioningService {

    private static final Logger log = LoggerFactory.getLogger(UserProvisioningService.class);

    private final UserRepository userRepository;

    public UserProvisioningService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    // Creates shadow user on first expense. Idempotent — safe to call on every create.
    @Transactional
    public User provisionUser(UUID userId) {
        return userRepository.findById(userId)
                .orElseGet(() -> {
                    log.info("Provisioning new shadow user in expense-service: userId={}", userId);
                    return userRepository.save(new User(userId));
                });
    }
}
