package com.portal_management.controller;

import com.portal_management.payload.request.packages.PackageRequest;
import com.portal_management.payload.response.packages.PackageResponse;
import com.portal_management.service.PackageService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/packages")
@RequiredArgsConstructor
public class PackageController {

    private static final Logger log = LoggerFactory.getLogger(PackageController.class);

    private final PackageService packageService;

    @PostMapping
    public ResponseEntity<PackageResponse> create(@RequestBody PackageRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(packageService.create(request));
    }

    @GetMapping
    public List<PackageResponse> getAll() {
        return packageService.getAll();
    }

    @GetMapping("/{id}")
    public PackageResponse getById(@PathVariable Long id) {
        return packageService.getById(id);
    }

    @GetMapping("/router/{routerId}")
    public List<PackageResponse> getByRouter(@PathVariable Long routerId) {
        log.info("Loading captive-portal packages for router {}", routerId);
        List<PackageResponse> packages = packageService.getByRouter(routerId);
        log.info("Returning {} captive-portal package(s) for router {}", packages.size(), routerId);
        return packages;
    }

    @PutMapping("/{id}")
    public PackageResponse update(@PathVariable Long id, @RequestBody PackageRequest request) {
        return packageService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        packageService.delete(id);
    }
}
