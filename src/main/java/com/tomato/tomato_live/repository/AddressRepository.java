package com.tomato.tomato_live.repository;

import com.tomato.tomato_live.entity.Address;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface AddressRepository extends JpaRepository<Address, UUID> {

    Optional<Address> findByIdAndUser_Id(UUID addressId, UUID userId);
}