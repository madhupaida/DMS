package com.dms.controller;

import com.dms.dto.*;
import com.dms.service.ApplicationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Application management endpoints — all tenant-scoped.
 * Tenant is resolved automatically from the X-Tenant-ID header by TenantFilter.
 */
@RestController
@RequestMapping("/api/applications")
@RequiredArgsConstructor
public class ApplicationController {

    private final ApplicationService appService;

    @GetMapping
    public ResponseEntity<List<ApplicationResponse>> getAll() {
        return ResponseEntity.ok(appService.listAll());
    }

    @GetMapping("/{name}")
    public ResponseEntity<ApplicationResponse> getByName(@PathVariable String name) {
        return ResponseEntity.ok(appService.getByName(name));
    }

    @GetMapping("/{name}/stats")
    public ResponseEntity<AppStats> getStats(@PathVariable String name) {
        return ResponseEntity.ok(appService.getStats(name));
    }

    @PostMapping
    public ResponseEntity<ApplicationResponse> create(@RequestBody ApplicationRequest request) {
        return ResponseEntity.ok(appService.create(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApplicationResponse> update(@PathVariable Long id,
                                                       @RequestBody ApplicationRequest request) {
        return ResponseEntity.ok(appService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        appService.deactivate(id);
        return ResponseEntity.noContent().build();
    }
}
