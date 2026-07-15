package com.febin.ecomm.user.event;

import com.febin.ecomm.auth.event.UserRegisteredEvent; // Clean downward import path
import com.febin.ecomm.user.model.UserProfileModel;
import com.febin.ecomm.user.repository.UserRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class UserRegistrationListener {

    private final UserRepository userRepository;

    public UserRegistrationListener(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /**
     * @ TransactionalEventListener ensures this profile creation runs inside
     * the exact same active transaction database block as the registration.
     */
    @TransactionalEventListener(phase = TransactionPhase.BEFORE_COMMIT)
    public void onUserRegistered(UserRegisteredEvent event) {
        UserProfileModel blankProfile = new UserProfileModel();
        blankProfile.setId(event.getUserId()); // Uses the broadcasted ID

        userRepository.save(blankProfile);
    }
}
