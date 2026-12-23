package com.helmy.ecommerce.user;

public record AddressResponse(Long id, String label, String address, String phone) {
    static AddressResponse from(ShippingAddress address) {
        return new AddressResponse(address.getId(), address.getLabel(), address.getAddress(), address.getPhone());
    }
}
