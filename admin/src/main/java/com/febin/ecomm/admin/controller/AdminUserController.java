package com.febin.ecomm.admin.controller;

import com.febin.ecomm.admin.responseAndDto.GetAllUserResponse;
import com.febin.ecomm.admin.service.AdminUserService;
import com.febin.ecomm.shared.ReqAndResDto.ApiResponseDto;
import com.febin.ecomm.shared.ReqAndResDto.PaginatedResponse;
import jakarta.validation.constraints.Min;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
@Validated
public class AdminUserController {

    @Autowired
    private AdminUserService adminUserService;

    private static final Logger log = LoggerFactory.getLogger(AdminUserController.class);

    // GET ALL USERS
    // desc or asc
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/get-all-users")
    public ResponseEntity<ApiResponseDto<PaginatedResponse<GetAllUserResponse>>> getAllUsers(
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "Page number must be non-negative") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir
    ) {
        log.info("GET /get-users - page={}, size={}, sortBy={}, sortDir={}", page, size, sortBy, sortDir);
        return ResponseEntity.ok(ApiResponseDto.success(adminUserService.getAllUsers(page, size, sortBy, sortDir)));
    }
}
