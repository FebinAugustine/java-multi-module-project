package com.febin.ecomm.user.userReqAndResDto;

import com.febin.ecomm.user.model.UserAddressModel;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UserGetUserByIdResponse {
    private Long id;
    private String name;
    private String email;
    private String role;

    private String phoneNo;
    private String gender;
    private LocalDate birthday;

    // FIXED: Added a property slot to hold the customer's addresses
    private List<UserAddressModel> addresses;
    private String image;
}
