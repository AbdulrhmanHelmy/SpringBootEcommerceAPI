package com.helmy.ecommerce.user;

import com.helmy.ecommerce.common.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping({"/v1/user", "/user"})
public class UserController {
    private final UserService users;

    public UserController(UserService users) {
        this.users = users;
    }

    @GetMapping
    public ApiResponse<UserProfile> get() {
        return new ApiResponse<>("User retrieved", users.profile());
    }
}
