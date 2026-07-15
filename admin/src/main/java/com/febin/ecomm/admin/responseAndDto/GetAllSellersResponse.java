package com.febin.ecomm.admin.responseAndDto;

import lombok.Data;

@Data
public class GetAllSellersResponse {
    private Long id;
    private String name;
    private String email;

    public GetAllSellersResponse() {
    }

    public GetAllSellersResponse(Long id, String name, String email) {
        this.id = id;
        this.name = name;
        this.email = email;
    }
}
