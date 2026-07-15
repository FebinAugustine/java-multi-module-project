package com.febin.ecomm.user.userReqAndResDto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserProfileImageUploadResponse {
    private String fileName;
    private String message;
    private String oldImageDeletedMessage;

}
