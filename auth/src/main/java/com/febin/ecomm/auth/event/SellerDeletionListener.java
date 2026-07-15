package com.febin.ecomm.auth.event;

import com.febin.ecomm.auth.repository.SellerAuthRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class SellerDeletionListener {

    private final SellerAuthRepository sellerAuthRepository;

    @TransactionalEventListener(phase = TransactionPhase.BEFORE_COMMIT)
    public void onSellerDeleted(SellerDeletedEvent event) {
        log.info("Intercepted seller account termination event. Purging login credentials for Seller ID: {}", event.getUserId());

        sellerAuthRepository.deleteById(event.getUserId());

        log.info("Seller login authentication records permanently erased for Seller ID: {}", event.getUserId());
    }
}
