package com.febin.ecomm.seller.serviceImpl;

import com.febin.ecomm.auth.event.SellerDeletedEvent;
import com.febin.ecomm.auth.model.SellerModel;
import com.febin.ecomm.auth.model.UserModel;
import com.febin.ecomm.auth.repository.SellerAuthRepository;
import com.febin.ecomm.security.exception.ResourceNotFoundException;
import com.febin.ecomm.seller.model.SellerBusinessAddress;
import com.febin.ecomm.seller.model.SellerProfileModel;
import com.febin.ecomm.seller.repository.SellerRepository;
import com.febin.ecomm.seller.sellerReqAndResDto.SellerGetSellerByIdResponse;
import com.febin.ecomm.seller.sellerReqAndResDto.SellerProfileImageUploadResponse;
import com.febin.ecomm.seller.sellerReqAndResDto.SellerProfileUpdateRequest;
import com.febin.ecomm.seller.sellerReqAndResDto.SellerProfileUpdateResponse;
import com.febin.ecomm.seller.service.SellerFileService;
import com.febin.ecomm.seller.service.SellerService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

import static com.febin.ecomm.security.utils.GetALong.getALong;

@Service
@Slf4j
public class SellerServiceImpl implements SellerService {

    private final SellerRepository sellerRepository;
    private final SellerAuthRepository sellerAuthRepository;
    private final SellerFileService sellerFileService;
    private final ApplicationEventPublisher eventPublisher;

    private final String path;

    // Standardized on constructor injection over raw @Autowired field mapping
    public SellerServiceImpl(
            SellerRepository sellerRepository,
            SellerAuthRepository sellerAuthRepository,
            SellerFileService sellerFileService, ApplicationEventPublisher eventPublisher,
            @Value("${project.image}") String path
    ) {
        this.sellerRepository = sellerRepository;
        this.sellerAuthRepository = sellerAuthRepository;
        this.sellerFileService = sellerFileService;
        this.eventPublisher = eventPublisher;
        this.path = path;
    }

    @Override
    @Transactional(readOnly = true)
    public SellerGetSellerByIdResponse getSellerById() {
        // 1. Read directly from the secure, server-managed thread context
        Authentication authentication = SecurityContextHolder
                .getContext()
                .getAuthentication();

        Long currentSellerId = getALong(authentication);
        log.info("LoggedIn Seller: {}", currentSellerId);

        // 2. Fetch the auth credentials (owns name/email/role)
        SellerModel credentials = sellerAuthRepository
                .findById(currentSellerId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Authentication account not found with id: " + currentSellerId));

        // 3. Fetch the seller profile (owns company details + embedded address)
        SellerProfileModel profile = ensureProfile(currentSellerId);

        Long sellerId = credentials.getId();
        String name = credentials.getName();
        String email = credentials.getEmail();
        String role = credentials.getRoles();

        String companyName = profile.getCompanyName();
        String supportPhoneNumber = profile.getSupportPhoneNumber();
        String taxIdentificationNumber = profile.getTaxIdentificationNumber();

        // Embedded address (single object, NOT a join) — kept exactly as required
        SellerBusinessAddress businessAddress = profile.getBusinessAddress();

        return new SellerGetSellerByIdResponse(
                sellerId,
                name,
                email,
                role,
                companyName,
                supportPhoneNumber,
                taxIdentificationNumber,
                businessAddress
        );
    }

    @Override
    @Transactional // CRITICAL: Enforces that the update commits as a single atomic unit
    public SellerProfileUpdateResponse updateSeller(SellerProfileUpdateRequest updateRequest) {

        // 1. Resolve the active seller from the secure context (no path variable)
        Authentication authentication = SecurityContextHolder
                .getContext()
                .getAuthentication();

        Long activeSellerId = getALong(authentication);
        log.info("Seller Id from Backend: {}", activeSellerId);

        SellerModel credentials = sellerAuthRepository
                .findById(activeSellerId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Authentication account not found with id: " + activeSellerId));

        if (updateRequest.getName() != null && !updateRequest.getName().isBlank()) {
            credentials.setName(updateRequest.getName().trim());
        }
        if (updateRequest.getEmail() != null && !updateRequest.getEmail().isBlank()) {
            credentials.setEmail(updateRequest.getEmail().trim());
        }

        // 2. Fetch current database state (Fetch-Then-Save pattern)
        SellerProfileModel profile = ensureProfile(activeSellerId);

        // 3. Null-safe corporate profile fields update
        if (updateRequest.getCompanyName() != null && !updateRequest.getCompanyName().isBlank()) {
            profile.setCompanyName(updateRequest.getCompanyName().trim());
        }
        if (updateRequest.getSupportPhoneNumber() != null && !updateRequest.getSupportPhoneNumber().isBlank()) {
            profile.setSupportPhoneNumber(updateRequest.getSupportPhoneNumber().trim());
        }
        if (updateRequest.getTaxIdentificationNumber() != null && !updateRequest.getTaxIdentificationNumber().isBlank()) {
            profile.setTaxIdentificationNumber(updateRequest.getTaxIdentificationNumber().trim());
        }

        // 4. Null-safe embedded business address update (address stays @Embedded, no join)
        if (hasAddressUpdates(updateRequest)) {
            // Lazy initialization: create the embedded object if it doesn't exist yet
            if (profile.getBusinessAddress() == null) {
                profile.setBusinessAddress(new SellerBusinessAddress());
            }
            SellerBusinessAddress address = profile.getBusinessAddress();

            if (updateRequest.getStreetAddress() != null && !updateRequest.getStreetAddress().isBlank()) {
                address.setRegisteredAddressLine(updateRequest.getStreetAddress().trim());
            }
            if (updateRequest.getCity() != null && !updateRequest.getCity().isBlank()) {
                address.setCity(updateRequest.getCity().trim());
            }
            if (updateRequest.getState() != null && !updateRequest.getState().isBlank()) {
                address.setState(updateRequest.getState().trim());
            }
            if (updateRequest.getZipCode() != null && !updateRequest.getZipCode().isBlank()) {
                address.setZipCode(updateRequest.getZipCode().trim());
            }
            if (updateRequest.getCountry() != null && !updateRequest.getCountry().isBlank()) {
                address.setCountry(updateRequest.getCountry().trim());
            }
        }

        // 5. Commit changes (Hibernate writes only modified columns)
        SellerProfileModel updatedSeller = sellerRepository.save(profile);


        log.info("Seller profile properties synchronized successfully for seller ID: {}", activeSellerId);
        return new SellerProfileUpdateResponse(
                updatedSeller.getId(),
                credentials.getName(),
                credentials.getEmail(),
                updatedSeller.getCompanyName(),
                updatedSeller.getSupportPhoneNumber(),
                updatedSeller.getTaxIdentificationNumber(),
                updatedSeller.getImage(),
                updatedSeller.getBusinessAddress()
        );
    }

    @Override
    @Transactional // CRITICAL: Complete rollback if the auth deletion step fails
    public String deleteSeller() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        Long sellerId = getALong(authentication);
        log.info("Initiating account termination workflow for Seller ID: {}", sellerId);

        // 1. Fetch and destroy the seller profile metadata
        SellerProfileModel profile = sellerRepository.findById(sellerId)
                .orElseThrow(() -> new ResourceNotFoundException("Account record registry missing for ID: " + sellerId));

        sellerRepository.delete(profile);

        // 2. BROADCAST EVENT: Command the auth module to securely wipe out login credentials
        eventPublisher.publishEvent(new SellerDeletedEvent(sellerId));

        log.info("Profile data records successfully dropped for seller ID: {}", sellerId);
        return "Your seller account records and profile configurations have been permanently removed from our platform metrics.";
    }

    /**
     * Returns the seller's profile, creating a blank one on demand if it does not yet exist.
     *
     * <p>Guards against the gap where a seller auth account exists (e.g. a seeded account or one
     * created before the {@code SellerRegisteredEvent} listener was wired) but no {@code seller_profiles}
     * row was ever written. Without this, lookups would throw
     * "Profile entity records missing for target tracking link". Mirrors the same defensive
     * pattern used in the user module.</p>
     */
    private SellerProfileModel ensureProfile(Long sellerId) {
        return sellerRepository.findById(sellerId)
                .orElseGet(() -> {
                    SellerProfileModel blank = new SellerProfileModel();
                    blank.setId(sellerId);
                    log.info("Auto-provisioning missing seller profile for id: {}", sellerId);
                    return sellerRepository.save(blank);
                });
    }

    @Override
    @Transactional
    public SellerProfileImageUploadResponse updateSellerProfileImage(MultipartFile image) throws IOException {

        // 1. Read directly from the secure, server-managed thread context
        Authentication authentication = SecurityContextHolder
                .getContext()
                .getAuthentication();

        Long sellerId = getALong(authentication);
        log.info("Image for Seller with Id: {}", sellerId);

        SellerProfileModel profile = ensureProfile(sellerId);

        String oldFileName = profile.getImage();
        String newFileName = sellerFileService.uploadImage(path, image);

        profile.setImage(newFileName);
        sellerRepository.save(profile);

        String deletionMessage = "Initial allocation successful.";
        if (oldFileName != null && !oldFileName.isEmpty()) {
            try {
                sellerFileService.deleteImage(path, oldFileName);
                deletionMessage = "Old resource asset successfully purged.";
            } catch (IOException e) {
                deletionMessage = "New file bound, old asset purge deferred.";
                log.error("Failed to delete old storage asset: {}", oldFileName, e);
            }
        }
        return new SellerProfileImageUploadResponse(newFileName, "Profile picture updated.", deletionMessage);
    }

    // Pure helper to check if the request payload contains any address fields
    private boolean hasAddressUpdates(SellerProfileUpdateRequest request) {
        return request.getStreetAddress() != null ||
                request.getCity() != null ||
                request.getState() != null ||
                request.getZipCode() != null ||
                request.getCountry() != null;
    }
}
