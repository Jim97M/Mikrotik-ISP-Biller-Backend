package com.portal_management.service.impl;

import com.portal_management.entity.Router;
import com.portal_management.exception.PackageNotFoundException;
import com.portal_management.exception.RouterNotFoundException;
import com.portal_management.payload.request.packages.PackageRequest;
import com.portal_management.payload.response.packages.PackageResponse;
import com.portal_management.repository.PackageRepository;
import com.portal_management.repository.RouterRepository;
import com.portal_management.service.PackageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PackageServiceImpl implements PackageService {

    private final PackageRepository packageRepository;
    private final RouterRepository routerRepository;

    @Override
    public PackageResponse create(PackageRequest request) {
        Router router = routerRepository.findById(request.getRouterId())
                .orElseThrow(() -> new RouterNotFoundException(request.getRouterId()));

        com.portal_management.entity.Package pkg = com.portal_management.entity.Package.builder()
                .name(request.getName())
                .type(request.getType())
                .limitValue(request.getLimitValue())
                .price(request.getPrice())
                .mikrotikProfile(request.getMikrotikProfile())
                .router(router)
                .build();

        return toResponse(packageRepository.save(pkg));
    }

    @Override
    public PackageResponse getById(Long id) {
        return toResponse(packageRepository.findById(id)
                .orElseThrow(() -> new PackageNotFoundException(id)));
    }

    @Override
    public List<PackageResponse> getByRouter(Long routerId) {
        return packageRepository.findByRouterId(routerId).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Override
    public List<PackageResponse> getAll() {
        return packageRepository.findAll().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Override
    public PackageResponse update(Long id, PackageRequest request) {
        com.portal_management.entity.Package pkg = packageRepository.findById(id)
                .orElseThrow(() -> new PackageNotFoundException(id));

        Router router = routerRepository.findById(request.getRouterId())
                .orElseThrow(() -> new RouterNotFoundException(request.getRouterId()));

        pkg.setName(request.getName());
        pkg.setType(request.getType());
        pkg.setLimitValue(request.getLimitValue());
        pkg.setPrice(request.getPrice());
        pkg.setMikrotikProfile(request.getMikrotikProfile());
        pkg.setRouter(router);

        return toResponse(packageRepository.save(pkg));
    }

    @Override
    public void delete(Long id) {
        if (!packageRepository.existsById(id)) {
            throw new PackageNotFoundException(id);
        }
        packageRepository.deleteById(id);
    }

    private PackageResponse toResponse(com.portal_management.entity.Package pkg) {
        return PackageResponse.builder()
                .id(pkg.getId())
                .name(pkg.getName())
                .type(pkg.getType())
                .limitValue(pkg.getLimitValue())
                .price(pkg.getPrice())
                .mikrotikProfile(pkg.getMikrotikProfile())
                .routerId(pkg.getRouter().getId())
                .build();
    }
}
