package com.foodapp.user.service;

import com.foodapp.common.ApiException;
import com.foodapp.user.dto.UserDtos.AddressRequest;
import com.foodapp.user.dto.UserDtos.AddressResponse;
import com.foodapp.user.entity.Address;
import com.foodapp.user.repo.AddressRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AddressService {
    private static final int MAX_ADDRESSES = 10;
    private final AddressRepository repo;

    public AddressService(AddressRepository repo) { this.repo = repo; }

    public List<AddressResponse> list(Long userId) {
        return repo.findAllForUser(userId).stream().map(this::toDto).toList();
    }

    @Transactional
    public AddressResponse create(Long userId, AddressRequest req) {
        long count = repo.countByUserId(userId);
        if (count >= MAX_ADDRESSES) throw ApiException.badRequest("Maximum " + MAX_ADDRESSES + " addresses allowed");
        Address a = new Address();
        a.setUserId(userId);
        apply(a, req);
        boolean makeDefault = req.isDefault() || count == 0;
        if (makeDefault) repo.clearDefault(userId);
        a.setDefault(makeDefault);
        return toDto(repo.save(a));
    }

    @Transactional
    public AddressResponse update(Long userId, Long id, AddressRequest req) {
        Address a = find(userId, id);
        apply(a, req);
        if (req.isDefault()) {
            repo.clearDefault(userId);
            a.setDefault(true);
        }
        return toDto(repo.save(a));
    }

    @Transactional
    public void delete(Long userId, Long id) {
        Address a = find(userId, id);
        boolean wasDefault = a.isDefault();
        repo.delete(a);
        repo.flush();
        if (wasDefault) {
            repo.findAllForUser(userId).stream().findFirst()
                .ifPresent(x -> { x.setDefault(true); repo.save(x); });
        }
    }

    private Address find(Long userId, Long id) {
        return repo.findByIdAndUserId(id, userId).orElseThrow(() -> ApiException.notFound("Address not found"));
    }

    private void apply(Address a, AddressRequest r) {
        a.setLabel(r.label());
        a.setLine1(r.line1().trim());
        a.setLine2(r.line2());
        a.setCity(r.city());
        a.setPincode(r.pincode());
        a.setLat(r.lat());
        a.setLng(r.lng());
    }

    private AddressResponse toDto(Address a) {
        return new AddressResponse(a.getId(), a.getLabel(), a.getLine1(), a.getLine2(), a.getCity(),
                a.getPincode(), a.getLat(), a.getLng(), a.isDefault());
    }
}
