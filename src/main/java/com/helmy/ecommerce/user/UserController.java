package com.helmy.ecommerce.user;

import com.helmy.ecommerce.common.ApiResponse;
import jakarta.validation.constraints.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping({"/v1/user", "/user"})
public class UserController {
    private final UserService users;

    public UserController(UserService users) {
        this.users = users;
    }

    public record ProfileRequest(@NotBlank @Size(max = 80) String username) {}

    @PutMapping
    public ApiResponse<UserProfile> update(@Valid @RequestBody ProfileRequest request) {
        return new ApiResponse<>("Profile updated", users.updateProfile(request.username()));
    }

    @GetMapping("/addresses")
    public ApiResponse<List<AddressResponse>> addresses() {
        return new ApiResponse<>("Addresses retrieved", users.listAddresses());
    }

    @PostMapping("/addresses")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<AddressResponse> add(@Valid @RequestBody AddressRequest request) {
        return new ApiResponse<>("Address created", users.saveAddress(null, request));
    }

    @PutMapping("/addresses/{id}")
    public ApiResponse<AddressResponse> updateAddress(@PathVariable @Positive Long id, @Valid @RequestBody AddressRequest request) {
        return new ApiResponse<>("Address updated", users.saveAddress(id, request));
    }

    @DeleteMapping("/addresses/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAddress(@PathVariable @Positive Long id) {
        users.deleteAddress(id);
    }

    @GetMapping
    public ApiResponse<UserProfile> get() {
        return new ApiResponse<>("User retrieved", users.profile());
    }
}
