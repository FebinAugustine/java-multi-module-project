package com.febin.ecomm.auth.event;

public class SellerRegisteredEvent {
    private final Long userId;

    public SellerRegisteredEvent(Long userId) {
        this.userId = userId;
    }

    public Long getUserId() {
        return userId;
    }
}
