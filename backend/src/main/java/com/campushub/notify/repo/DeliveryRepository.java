package com.campushub.notify.repo;

import com.campushub.notify.domain.Delivery;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DeliveryRepository extends JpaRepository<Delivery, Delivery.PK> {
    List<Delivery> findByContentId(Long contentId);
    List<Delivery> findByUserIdAndState(Long userId, String state);
}
