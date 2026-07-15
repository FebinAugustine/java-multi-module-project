package com.febin.ecomm.admin.service;

import com.febin.ecomm.admin.responseAndDto.GetAllSellersResponse;
import com.febin.ecomm.shared.ReqAndResDto.PaginatedResponse;

public interface AdminSellerService {
    // Get All Users With Pagination
    PaginatedResponse<GetAllSellersResponse> getAllSellers(int page, int size, String sortBy, String sortDir);
}
