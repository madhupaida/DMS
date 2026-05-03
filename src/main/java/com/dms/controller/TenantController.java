package com.dms.controller;

import com.dms.dto.ApiResponse;
import com.dms.tenant.Tenant;
import com.dms.tenant.TenantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * D. Multi-Tenant management API.
 * Only SUPER_ADMIN can manage tenants.
 */
@RestController
@RequestMapping("/api/admin/tenants")
@RequiredArgsConstructor
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class TenantController {

    private final TenantRepository tenantRepository;

    @GetMapping
    public ResponseEntity<ApiResponse<List<Tenant>>> list() {
        return ResponseEntity.ok(ApiResponse.<List<Tenant>>builder()
                .success(true).data(tenantRepository.findAll()).build());
    }

    @PostMapping
    public ResponseEntity<ApiResponse<Tenant>> create(@RequestBody Tenant tenant) {
        Tenant saved = tenantRepository.save(tenant);
        return ResponseEntity.ok(ApiResponse.<Tenant>builder().success(true).data(saved).build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deactivate(@PathVariable String id) {
        tenantRepository.findById(id).ifPresent(t -> {
            t.setActive(false);
            tenantRepository.save(t);
        });
        return ResponseEntity.ok(ApiResponse.<Void>builder().success(true).message("Tenant deactivated").build());
    }
}
