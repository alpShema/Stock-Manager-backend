package com.example.dalyda_backend_stockmanager.repositories;

import com.example.dalyda_backend_stockmanager.entities.UserAudit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface UserAuditRepository extends JpaRepository<UserAudit, UUID> {
    Page<UserAudit> findByUserIdOrderByPerformedAtDesc(UUID userId, Pageable pageable);
    Page<UserAudit> findAllByOrderByPerformedAtDesc(Pageable pageable);
}
