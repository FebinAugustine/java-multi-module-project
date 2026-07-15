package com.febin.ecomm.seller.event;

import com.febin.ecomm.auth.event.SellerRegisteredEvent;
import com.febin.ecomm.seller.model.SellerProfileModel;
import com.febin.ecomm.seller.repository.SellerRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class SellerRegistrationListener {

    private final SellerRepository sellerRepository;

    public SellerRegistrationListener(SellerRepository sellerRepository) {
        this.sellerRepository = sellerRepository;
    }

    /**
     * Creates a blank seller profile row keyed to the newly registered seller's auth ID,
     * inside the same transaction as the signup (BEFORE_COMMIT) so the profile exists
     * before get-seller/update-seller are ever called.
     */
    @TransactionalEventListener(phase = TransactionPhase.BEFORE_COMMIT)
    public void onSellerRegistered(SellerRegisteredEvent event) {
        SellerProfileModel blankProfile = new SellerProfileModel();
        blankProfile.setId(event.getUserId()); // Uses the broadcasted ID

        sellerRepository.save(blankProfile);
    }
}
