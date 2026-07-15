package com.febin.ecomm.admin.responseAndDto;

import lombok.Data;

@Data
public class GetAllUserResponse {
    private Long id;
    private String name;
    private String email;

    public GetAllUserResponse() {
    }

    public GetAllUserResponse(Long id, String name, String email) {
        this.id = id;
        this.name = name;
        this.email = email;
    }
}
