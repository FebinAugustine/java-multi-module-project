package com.febin.ecomm.admin.service;

import com.febin.ecomm.admin.responseAndDto.GetAllUserResponse;
import com.febin.ecomm.shared.ReqAndResDto.PaginatedResponse;

public interface AdminUserService {
    // Get All Users With Pagination
    PaginatedResponse<GetAllUserResponse> getAllUsers(int page, int size, String sortBy, String sortDir);
}
