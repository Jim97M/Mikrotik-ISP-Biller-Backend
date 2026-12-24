package com.portal_management.service;

import com.portal_management.payload.request.packages.PackageRequest;
import com.portal_management.payload.response.packages.PackageResponse;

import java.util.List;

public interface PackageService {
    PackageResponse create(PackageRequest request);
    PackageResponse getById(Long id);
    List<PackageResponse> getByRouter(Long routerId);
    List<PackageResponse> getAll();
    PackageResponse update(Long id, PackageRequest request);
    void delete(Long id);
}
