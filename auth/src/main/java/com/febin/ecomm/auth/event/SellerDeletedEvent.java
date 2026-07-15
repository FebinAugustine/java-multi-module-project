package com.febin.ecomm.auth.event;

public class SellerDeletedEvent {
    private final Long userId;

    public SellerDeletedEvent(Long userId) {
        this.userId = userId;
    }

    public Long getUserId() {
        return userId;
    }
}
