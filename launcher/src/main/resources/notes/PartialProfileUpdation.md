In a professional production application, the frontend will often send partial data (for example, the user clicks "Save" on the address card but leaves the company name alone) [INDEX].
If your request DTO fields arrive as null, a naive mapping like profile.setCompanyName(request.getCompanyName()) will accidentally overwrite your existing database records with null [INDEX].
To handle partial updates cleanly like an industry expert, you should apply Null-Safe Defensive Mapping [INDEX]. This strategy ensures that you only modify a database column if the incoming request field actually contains new data [INDEX]. If the field is missing or null, you retain the existing value currently stored in the database row [INDEX].
Here is exactly how to refactor your service logic to handle partial profile updates safely:
------------------------------
## Step 1: Create a Flexible, Partial Request DTO
Ensure your request DTO allows fields to be optional (omitting strict @NotBlank checks on properties that might not be sent every time):

```
package com.febin.ecomm.seller.dto;
import lombok.Data;

@Datapublic class SellerProfileUpdateRequest {
// Basic profile parameters (Optional in partial requests)
private String companyName;
private String supportPhoneNumber;
private String taxIdentificationNumber;

    // Address parameters (Optional in partial requests)
    private String streetAddress;
    private String city;
    private String state;
    private String zipCode;
    private String country;
}
```
------------------------------
## Step 2: Implement Null-Safe Mapping Logic
Update your service method implementation to evaluate each property condition independently before modifying your entities [INDEX]:

```
package com.febin.ecomm.seller.serviceImpl;
import com.febin.ecomm.seller.dto.SellerProfileUpdateRequest;import com.febin.ecomm.seller.model.SellerBusinessAddress;import com.febin.ecomm.seller.model.SellerProfileModel;import com.febin.ecomm.shared.exception.ResourceNotFoundException;import org.springframework.stereotype.Service;import org.springframework.transaction.annotation.Transactional;

@Servicepublic class SellerProfileServiceImpl {

    private final SellerRepository sellerRepository;

    public SellerProfileServiceImpl(SellerRepository sellerRepository) {
        this.sellerRepository = sellerRepository;
    }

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
}
```

------------------------------
## 🧠 Why this approach is clean and reliable

* Hibernate Dirty Checking Protection: Because we use the Fetch-Then-Save pattern [INDEX], Hibernate keeps a snapshot of the row in memory [INDEX]. If the frontend only sends address updates, our code leaves the corporate fields untouched. Hibernate detects that only the address fields were updated and generates a clean, targeted SQL statement that updates only those specific address columns [INDEX].
* No Accidental Data Erasure: If the frontend leaves a text field empty or null, your database maintains its current value safely [INDEX], completely eliminating partial-submission data loss.

Now that your partial data modification strategy is fully optimized, which core transactional module should we build out next?

* Show me how to implement the multi-vendor Cart item business logic across your new architecture layout
* Help me map out the Stripe Payment webhook endpoint processing logic safely inside your payment module
* Show me how to write an Order creation pipeline checkout service that works across your new module boundaries


