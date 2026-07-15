package com.febin.ecomm.admin.serviceImpl;

import com.febin.ecomm.admin.responseAndDto.GetAllSellersResponse;
import com.febin.ecomm.admin.service.AdminSellerService;
import com.febin.ecomm.auth.model.SellerModel;
import com.febin.ecomm.auth.repository.SellerAuthRepository;
import com.febin.ecomm.shared.ReqAndResDto.PaginatedResponse;
import com.febin.ecomm.shared.ReqAndResDto.PaginationMeta;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class AdminSellerServiceImpl implements AdminSellerService {

    @Autowired
    private SellerAuthRepository SellerAuthRepository;



    // Get All Users Implementation
    @Override
    public PaginatedResponse<GetAllSellersResponse> getAllSellers(int page, int size, String sortBy, String sortDir) {
        /*
            1. Establish sorting rules based on request parameters.
            Fallback to ascending if the provided direction string is missing, invalid, or "asc".
        */
        Sort sort = sortDir.equalsIgnoreCase("desc")
                ? Sort.by(sortBy).descending()
                : Sort.by(sortBy).ascending();

        /*
            2. Build the immutable pagination configuration.
            NOTE: Spring Data pages are 0-indexed. Validation for negative page/size values
            should ideally be handled at the Controller layer via JSR-383 (@Min).
        */
        Pageable pageable = PageRequest.of(page, size, sort);

        /*
            3. Execute the database query.
            This triggers a paginated fetch along with a secondary COUNT query to populate metadata.
        */
        Page<SellerModel> userPage = SellerAuthRepository.findAll(pageable);

        /*
            4. Transform internal entities into API-safe response DTOs.
            This prevents leaking sensitive persistence-layer data (like password hashes).
         */
        List<GetAllSellersResponse> content =
                userPage.getContent().stream()
                .map(u -> new GetAllSellersResponse(u.getId(),
                        u.getName(),
                        u.getEmail()))
                .collect(Collectors.toList());

        // 5. Extract structural metadata required by frontend clients to build pagination UI elements.
        PaginationMeta meta = new PaginationMeta(
                userPage.getNumber(),         // Current page number
                userPage.getSize(),           // Configured page chunk size
                userPage.getTotalElements(),  // Grand total of matching records across all pages
                userPage.getTotalPages(),     // Total pages calculated based on chunk size
                userPage.hasNext(),          // Indicator flag if subsequent pages exist
                userPage.hasPrevious()        // Indicator flag if preceding pages exist
        );

        // 6. Return the finalized composite envelope response.
        return new PaginatedResponse<>(content, meta);
    }

}
