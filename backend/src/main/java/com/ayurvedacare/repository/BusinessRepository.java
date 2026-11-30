package com.ayurvedacare.repository;

import com.ayurvedacare.model.Business;
import com.ayurvedacare.model.StoreStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BusinessRepository extends JpaRepository<Business, Long> {
    Optional<Business> findBySlug(String slug);
    Optional<Business> findByOwnerId(Long ownerId);
    boolean existsBySlug(String slug);
    List<Business> findByStoreStatus(StoreStatus storeStatus);
}
