package com.portal_management.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PackageRepository extends JpaRepository<com.portal_management.entity.Package, Long> {
    List<com.portal_management.entity.Package> findByRouterId(Long routerId);
}
