package com.febin.ecomm.seller.sellerReqAndResDto;


import lombok.Data;

@Data
public class SellerProfileUpdateRequest {

    private String name;
    private String email;
    // Basic profile parameters (Optional in partial requests)
    private String companyName;
    private String supportPhoneNumber;
    private String taxIdentificationNumber;
    private String image;

    // Address parameters (Optional in partial requests)
    private String streetAddress;
    private String city;
    private String state;
    private String zipCode;
    private String country;
}

/*

@Transactional
    public void updateSellerProfile(Long activeSellerId, SellerProfileUpdateRequest request) {
        // 1. Fetch current row state from the database (Fetch-Then-Save pattern)
        SellerProfileModel profile = sellerRepository.findById(activeSellerId)
                .orElseThrow(() -> new ResourceNotFoundException("Seller profile not found"));

        // ===================================================================
        // PHASE A: Null-Safe Corporate Profile Fields Update
        // ===================================================================
        if (request.getCompanyName() != null && !request.getCompanyName().isBlank()) {
            profile.setCompanyName(request.getCompanyName().trim());
        }
        if (request.getSupportPhoneNumber() != null && !request.getSupportPhoneNumber().isBlank()) {
            profile.setSupportPhoneNumber(request.getSupportPhoneNumber().trim());
        }
        if (request.getTaxIdentificationNumber() != null && !request.getTaxIdentificationNumber().isBlank()) {
            profile.setTaxIdentificationNumber(request.getTaxIdentificationNumber().trim());
        }

        // ===================================================================
        // PHASE B: Null-Safe Embedded Address Fields Update
        // ===================================================================
        // Check if any address field is included in the request payload
        if (hasAddressUpdates(request)) {

            // Lazy Initialization: Create the embedded object structure if it doesn't exist yet
            if (profile.getBusinessAddress() == null) {
                profile.setBusinessAddress(new SellerBusinessAddress());
            }

            SellerBusinessAddress address = profile.getBusinessAddress();

            if (request.getStreetAddress() != null && !request.getStreetAddress().isBlank()) {
                address.setRegisteredAddressLine(request.getStreetAddress().trim());
            }
            if (request.getCity() != null && !request.getCity().isBlank()) {
                address.setCity(request.getCity().trim());
            }
            if (request.getState() != null && !request.getState().isBlank()) {
                address.setState(request.getState().trim());
            }
            if (request.getZipCode() != null && !request.getZipCode().isBlank()) {
                address.setZipCode(request.getZipCode().trim());
            }
            if (request.getCountry() != null && !request.getCountry().isBlank()) {
                address.setCountry(request.getCountry().trim());
            }
        }

        // 2. Commit changes back to the database safely
        sellerRepository.save(profile); // Hibernate writes changes ONLY to modified columns!
    }

    // Pure helper function to check if the request payload contains any address fields
    private boolean hasAddressUpdates(SellerProfileUpdateRequest request) {
        return request.getStreetAddress() != null ||
               request.getCity() != null ||
               request.getState() != null ||
               request.getZipCode() != null ||
               request.getCountry() != null;
    }

 */

