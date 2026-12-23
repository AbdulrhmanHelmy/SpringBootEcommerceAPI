package com.helmy.ecommerce.user;

import com.helmy.ecommerce.audit.AuditService;
import com.helmy.ecommerce.common.ConflictException;
import com.helmy.ecommerce.common.Money;
import com.helmy.ecommerce.common.PageResponse;
import com.helmy.ecommerce.common.ResourceNotFoundException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class UserService {
    private final UserRepository users;
    private final EntityManager entityManager;
    private final ShippingAddressRepository addresses;
    private final AuditService audit;

    public UserService(UserRepository users, EntityManager entityManager, ShippingAddressRepository addresses, AuditService audit) {
        this.users = users;
        this.entityManager = entityManager;
        this.addresses = addresses;
        this.audit = audit;
    }

    public User getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || !(authentication.getPrincipal() instanceof User user)) {
            throw new BadCredentialsException("Authentication required");
        }
        return user;
    }

    public Long currentUserId() {
        return getCurrentUser().getId();
    }

    public UserProfile profile() {
        return UserProfile.from(getCurrentUser());
    }

    @Transactional
    public UserProfile updateProfile(String name) {
        User user = lockUser(currentUserId());
        user.setUsername(name.trim());
        audit.record("PROFILE_UPDATED", "USER", user.getId());
        return UserProfile.from(user);
    }

    @Transactional(readOnly = true)
    public List<AddressResponse> listAddresses() {
        return addresses.findByUserIdOrderById(currentUserId()).stream().map(AddressResponse::from).toList();
    }

    @Transactional
    public AddressResponse saveAddress(Long id, AddressRequest request) {
        User user = lockUser(currentUserId());
        ShippingAddress address = id == null ? new ShippingAddress() : ownedAddress(id);
        if (id == null && addresses.findByUserIdOrderById(user.getId()).size() >= 20) {
            throw new ConflictException("Address limit reached");
        }
        address.setUser(user);
        address.setLabel(request.label());
        address.setAddress(request.address());
        address.setPhone(request.phone());
        addresses.save(address);
        audit.record(id == null ? "ADDRESS_CREATED" : "ADDRESS_UPDATED", "ADDRESS", address.getId());
        return AddressResponse.from(address);
    }

    @Transactional
    public void deleteAddress(Long id) {
        lockUser(currentUserId());
        addresses.delete(ownedAddress(id));
        audit.record("ADDRESS_REMOVED", "ADDRESS", id);
    }

    private ShippingAddress ownedAddress(Long id) {
        return addresses.findByIdAndUserId(id, currentUserId()).orElseThrow(() -> new ResourceNotFoundException("Address not found"));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public PageResponse<UserProfile> customers(int page, int size) {
        return PageResponse.from(users.findByRole(Role.USER,
                PageRequest.of(page, size, Sort.by("id"))).map(UserProfile::from));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public User lockUser(Long id) {
        User user = users.findByIdForUpdate(id).orElseThrow(() -> new ResourceNotFoundException("User not found"));
        entityManager.refresh(user, LockModeType.PESSIMISTIC_WRITE);
        return user;
    }

    public BigDecimal addBalance(User user, BigDecimal amount) {
        user.setBalance(Money.amount(user.getBalance().add(amount)));
        users.save(user);
        return user.getBalance();
    }
}
