package com.foodapp.user.web;

import com.foodapp.user.dto.AuthDtos.UserDto;
import com.foodapp.user.dto.UserDtos.*;
import com.foodapp.user.security.AuthUser;
import com.foodapp.user.service.AddressService;
import com.foodapp.user.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/users/me")
public class UserController {
    private final UserService users;
    private final AddressService addresses;

    public UserController(UserService users, AddressService addresses) {
        this.users = users;
        this.addresses = addresses;
    }

    @GetMapping
    public UserDto me(@AuthenticationPrincipal AuthUser au) { return users.me(au.id()); }

    @PutMapping
    public UserDto update(@AuthenticationPrincipal AuthUser au, @Valid @RequestBody UpdateProfileRequest req) {
        return users.update(au.id(), req);
    }

    @GetMapping("/addresses")
    public List<AddressResponse> listAddresses(@AuthenticationPrincipal AuthUser au) {
        return addresses.list(au.id());
    }

    @PostMapping("/addresses")
    @ResponseStatus(HttpStatus.CREATED)
    public AddressResponse addAddress(@AuthenticationPrincipal AuthUser au, @Valid @RequestBody AddressRequest req) {
        return addresses.create(au.id(), req);
    }

    @PutMapping("/addresses/{id}")
    public AddressResponse updateAddress(@AuthenticationPrincipal AuthUser au, @PathVariable Long id,
                                         @Valid @RequestBody AddressRequest req) {
        return addresses.update(au.id(), id, req);
    }

    @DeleteMapping("/addresses/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAddress(@AuthenticationPrincipal AuthUser au, @PathVariable Long id) {
        addresses.delete(au.id(), id);
    }
}
