package com.dms.repository;

import com.dms.entity.Application;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ApplicationRepository extends JpaRepository<Application, Long> {
    List<Application> findByTenantIdAndActiveTrue(String tenantId);
    Optional<Application> findByNameAndTenantIdAndActiveTrue(String name, String tenantId);
}
