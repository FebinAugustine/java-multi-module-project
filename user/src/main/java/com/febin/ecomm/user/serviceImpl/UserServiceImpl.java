package com.febin.ecomm.user.serviceImpl;

import com.febin.ecomm.auth.event.UserDeletedEvent;
import com.febin.ecomm.auth.model.UserModel;
import com.febin.ecomm.auth.repository.UserAuthRepository;
import com.febin.ecomm.security.exception.AlreadyExistException;
import com.febin.ecomm.security.exception.ResourceNotFoundException;

import com.febin.ecomm.user.model.UserAddressModel;
import com.febin.ecomm.user.model.UserProfileModel;
import com.febin.ecomm.user.repository.UserRepository;
import com.febin.ecomm.user.service.UserFileService;
import com.febin.ecomm.user.service.UserService;
import com.febin.ecomm.user.userReqAndResDto.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

import static com.febin.ecomm.security.utils.GetALong.getALong;

@Service
@Slf4j
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final UserAuthRepository userAuthRepository;
    private final UserFileService userFileService;

    // Inside com.febin.ecomm.user.serviceImpl.UserServiceImpl
    private final ApplicationEventPublisher eventPublisher; // Inject via constructor

    private final String path;

    // Standardized on constructor injection over raw @Autowired field mapping
    public UserServiceImpl(
            UserRepository userRepository,
            UserAuthRepository userAuthRepository,
            UserFileService userFileService, ApplicationEventPublisher eventPublisher,
            @Value("${project.image}") String path
    ) {
        this.userRepository = userRepository;
        this.userAuthRepository = userAuthRepository;
        this.userFileService = userFileService;
        this.eventPublisher = eventPublisher;
        this.path = path;
    }

    @Override
    @Transactional // CRITICAL: Enforces that both updates commit together as a single atomic unit
    public UserProfileUpdateResponse updateUser(UserProfileUpdateRequest updateRequest) {

        // 1. Read directly from the secure, server-managed thread context
        Authentication authentication = SecurityContextHolder
                .getContext()
                .getAuthentication();

        Long activeUserId = getALong(authentication);
        log.info("User Id from Backend: {}", activeUserId);


        UserModel credentials = userAuthRepository
                .findById(activeUserId)
                .orElseThrow(() -> 
                        new ResourceNotFoundException("Authentication account not found with id: " + activeUserId));

        // 3. Fetch current database states (Fetch-Then-Save pattern)
        UserProfileModel profile = ensureProfile(activeUserId);


        // 4. Normalized Email Uniqueness Conflict Validation Guardrail
        String cleanEmail = updateRequest.getEmail().trim().toLowerCase();
        if (!credentials.getEmail().equalsIgnoreCase(cleanEmail)) {
            if (userAuthRepository.existsByEmail(cleanEmail)) {
                log.error("Aborting update: Email destination '{}' conflict caught.", cleanEmail);
                throw new AlreadyExistException("The provided email address is already linked to another user profile account.");
            }
        }

        // 5. Update Core Account Identification Layer (Auth Module Table)
        credentials.setName(updateRequest.getName().trim());
        credentials.setEmail(cleanEmail);
        userAuthRepository.save(credentials);

        // 6. Update Secondary Account Profile Layer (User Module Table)
        profile.setPhoneNumber(updateRequest.getPhoneNo() != null ? updateRequest.getPhoneNo().trim() : null);
        profile.setGender(updateRequest.getGender() != null ? updateRequest.getGender().trim() : null);
        profile.setDateOfBirth(updateRequest.getBirthday());
        userRepository.save(profile);

        String updatedName = credentials.getName();
        String updatedEmail = credentials.getEmail();

        String updatedPhoneNo = profile.getPhoneNumber();
        String updatedGender = profile.getGender();
        LocalDate updatedBirthday = profile.getDateOfBirth();

        log.info("Account properties synchronized successfully for user ID: {}", activeUserId);
        return new UserProfileUpdateResponse(
                updatedName,
                updatedEmail,
                updatedPhoneNo,
                updatedGender,
                updatedBirthday
        );
    }

    @Override
    @Transactional(readOnly = true)
    public UserGetUserByIdResponse getUserById() {
        // 1. Read directly from the secure, server-managed thread context
        Authentication authentication = SecurityContextHolder
                .getContext()
                .getAuthentication();

        Long currentUserId = getALong(authentication);
        log.info("LoggedI User: {}", currentUserId);

        UserModel credentials = null;
        UserProfileModel profile = null;

        if (currentUserId!= null) {
            credentials = userAuthRepository
                    .findById(currentUserId)
                    .orElseThrow(() ->
                            new ResourceNotFoundException("Authentication account not found with id: " + currentUserId));

            // 3. Fetch current database states (Fetch-Then-Save pattern)
            profile = ensureProfile(currentUserId);
        }

        assert credentials != null;
        Long userId = credentials.getId();
        String name = credentials.getName();
        String email = credentials.getEmail();
        String role = credentials.getRoles();

        String userPhone = profile.getPhoneNumber();
        String userGender = profile.getGender();
        LocalDate userBirthday = profile.getDateOfBirth();
        String userImage = profile.getImage();

        // Access the lazy collection within the active database transactional window
        List<UserAddressModel> userAddresses = profile.getAddresses();

        return new UserGetUserByIdResponse(
                userId,
                name,
                email,
                role,
                userPhone,
                userGender,
                userBirthday,
                userAddresses,
                userImage
        );
    }

    @Override
    @Transactional
    public UserProfileImageUploadResponse updateUserProfileImage(MultipartFile image) throws IOException {

        // 1. Read directly from the secure, server-managed thread context
        Authentication authentication = SecurityContextHolder
                .getContext()
                .getAuthentication();

        Long userId = getALong(authentication);
        log.info("Image for User with Id: {}", userId);

        UserProfileModel profile = ensureProfile(userId);

        String oldFileName = profile.getImage();
        String newFileName = userFileService.uploadImage(path, image);

        profile.setImage(newFileName);
        userRepository.save(profile);

        String deletionMessage = "Initial allocation successful.";
        if (oldFileName != null && !oldFileName.isEmpty()) {
            try {
                userFileService.deleteImage(path, oldFileName);
                deletionMessage = "Old resource asset successfully purged.";
            } catch (IOException e) {
                deletionMessage = "New file bound, old asset purge deferred.";
                log.error("Failed to delete old storage asset: {}", oldFileName, e);
            }
        }
        return new UserProfileImageUploadResponse(newFileName, "Profile picture updated.", deletionMessage);
    }

    @Override
    @Transactional // CRITICAL: Complete database rollback occurs if the auth deletion step fails
    public String deleteUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        Long userId = getALong(authentication); // Bypasses the class name, clean static call
        log.info("Initiating account termination workflow for User ID: {}", userId);

        // 1. Fetch and destroy profile metadata + cascading addresses rows
        UserProfileModel profile = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Account record registry missing for ID: " + userId));

        userRepository.delete(profile); // Drops user_profiles and cascading user_addresses rows instantly

        // 2. BROADCAST EVENT: Command the auth module to securely wipe out login credentials
        eventPublisher.publishEvent(new UserDeletedEvent(userId));

        log.info("Profile data records successfully dropped for user ID: {}", userId);
        return "Your account records and profile configurations have been permanently removed from our platform metrics.";
    }

    /**
     * Returns the user's profile, creating a blank one on demand if it does not yet exist.
     *
     * <p>This guards against the gap where an auth account exists (e.g. a seeded account or one
     * created before the {@code UserRegisteredEvent} listener was wired) but no {@code user_profiles}
     * row was ever written. Without this, lookups would throw
     * "Profile entity records missing for target tracking link".</p>
     */
    private UserProfileModel ensureProfile(Long userId) {
        return userRepository.findById(userId)
                .orElseGet(() -> {
                    UserProfileModel blank = new UserProfileModel();
                    blank.setId(userId);
                    log.info("Auto-provisioning missing user profile for id: {}", userId);
                    return userRepository.save(blank);
                });
    }
}


/*
//***********************************************************************************************
//*       PRODUCTION GRADE UPLOAD IMAGE WITH TRANSACTIONAL
//* *********************************************************************************************
//
//import org.springframework.transaction.annotation.Transactional;
//import org.springframework.transaction.support.TransactionSynchronization;
//import org.springframework.transaction.support.TransactionSynchronizationManager;
//import org.slf4j.Logger;
//import org.slf4j.LoggerFactory;
//
//private static final Logger logger = LoggerFactory.getLogger(YourClassName.class);
//
//@Override
//@Transactional // Required for transaction synchronization hooks
//public UserProfileImageUploadResponse updateUserProfileImage(Long userId, MultipartFile image) throws IOException {
//    UserProfileModel userFromDb = userRepository.findById(userId)
//            .orElseThrow(() -> new ResourceNotFoundException("User not found"));
//
//    // 1. Hold onto the old filename
//    String oldFileName = userFromDb.getImage();
//
//    // 2. Upload the new image (Throws error early if upload/validation fails)
//    String newFileName = fileService.uploadImage(path, image);
//
//    // 3. Update the model (Hibernate dirty checking handles the save automatically)
//    userFromDb.setImage(newFileName);
//
//    // USE ANY OF THE BELOW
//    // 4. Register Post-Commit File Deletion Hook - OLD WAY
//    if (oldFileName != null && !oldFileName.isEmpty()) {
//        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
//            @Override
//            public void afterCommit() {
//                // This block executes ONLY after the DB transaction has successfully committed
//                try {
//                    fileService.deleteImage(path, oldFileName);
//                } catch (IOException e) {
//                    // Log the error. Do not block the user response if disk cleanup fails.
//                    logger.error("Failed to delete old profile image after DB commit: {}", oldFileName, e);
//                }
//            }
//        });
//    }
//
//    // 4. Modern Lambda approach for post-commit deletion
//    if (oldFileName != null && !oldFileName.isEmpty()) {
//        TransactionSynchronizationManager.registerSynchronization(
//            (TransactionSynchronization) () -> {
//                try {
//                    fileService.deleteImage(path, oldFileName);
//                } catch (IOException e) {
//                    logger.error("Failed to delete old profile image after DB commit: {}", oldFileName, e);
//                }
//            }
//        );
//    }
//
//    return new UserProfileImageUploadResponse(
//            newFileName,
//            "Profile Image Updated Successfully"
//    );
//}
//*
//* ***********************************************************************
//            UPLOAD NEW AND DELETE OLD IMAGES FUNCTIONALITY
//*************************************************************************
//
//* import org.springframework.transaction.annotation.Transactional;
//import org.springframework.transaction.support.TransactionSynchronization;
//import org.springframework.transaction.support.TransactionSynchronizationManager;
//import java.util.List;
//
//@Override
//@Transactional
//public UserProfileImageUploadResponse updateUserProfileImages(Long userId, List<MultipartFile> images) throws IOException {
//    UserProfileModel userFromDb = userRepository.findById(userId)
//            .orElseThrow(() -> new ResourceNotFoundException("User not found"));
//
//    // 1. Snapshot the collection of old filenames to delete later
//    List<String> oldFileNames = List.copyOf(userFromDb.getImages());
//
//    // 2. Upload and optimize the new batch of images
//    List<String> newFileNames = fileService.uploadImages(path, images);
//
//    // 3. Update the model (Hibernate handles the SQL update)
//    userFromDb.setImages(newFileNames);
//
//    // 4. Multi-file post-commit deletion lambda
//    if (!oldFileNames.isEmpty()) {
//        TransactionSynchronizationManager.registerSynchronization(
//            (TransactionSynchronization) () -> {
//                for (String oldFile : oldFileNames) {
//                    if (oldFile != null && !oldFile.isEmpty()) {
//                        try {
//                            fileService.deleteImage(path, oldFile);
//                        } catch (IOException e) {
//                            logger.error("Failed to delete old profile image after DB commit: {}", oldFile, e);
//                        }
//                    }
//                }
//            }
//        );
//    }
//
//    return new UserProfileImageUploadResponse(
//            String.join(", ", newFileNames), // Return filenames as a readable string
//            "Profile Images Updated Successfully"
//    );
//}
//
//
// */
