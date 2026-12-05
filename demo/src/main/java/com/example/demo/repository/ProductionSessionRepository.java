package com.example.demo.repository;

import com.example.demo.entity.ProductionSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

@Repository
public interface ProductionSessionRepository extends JpaRepository<ProductionSession, Long>,
        JpaSpecificationExecutor<ProductionSession> {
}
