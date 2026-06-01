package com.campushub.receipt.repo;

import com.campushub.receipt.domain.Receipt;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReceiptRepository extends JpaRepository<Receipt, Receipt.PK> {
    List<Receipt> findByContentId(Long contentId);
    long countByContentId(Long contentId);
}
