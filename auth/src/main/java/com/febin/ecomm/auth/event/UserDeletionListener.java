package com.febin.ecomm.auth.event;

import com.febin.ecomm.auth.repository.UserAuthRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class UserDeletionListener {

    private final UserAuthRepository userAuthRepository;

    @TransactionalEventListener(phase = TransactionPhase.BEFORE_COMMIT)
    public void onUserDeleted(UserDeletedEvent event) {
        log.info("Intercepted account termination event. Purging login credentials for User ID: {}", event.getUserId());

        userAuthRepository.deleteById(event.getUserId());

        log.info("Login authentication records permanently erased for User ID: {}", event.getUserId());
    }
}
