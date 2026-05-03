package com.dms.service;

import com.dms.dto.ApplicationRequest;
import com.dms.dto.ApplicationResponse;
import com.dms.dto.AppStats;
import com.dms.entity.Application;
import com.dms.repository.ApplicationRepository;
import com.dms.repository.FileDocumentRepository;
import com.dms.service.storage.StorageService;
import com.dms.tenant.TenantContext;
import com.dms.tenant.TenantService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class ApplicationService {

    private final ApplicationRepository applicationRepository;
    private final FileDocumentRepository fileRepo;
    private final StorageService storageService;
    private final TenantService tenantService;

    public ApplicationResponse create(ApplicationRequest request) {
        String tenantId    = TenantContext.getTenant();
        String bucketName  = tenantService.tenantBucket(request.getName().toLowerCase().replaceAll("[^a-z0-9-]", "-"));

        storageService.ensureBucketExists(bucketName);

        Application app = Application.builder()
                .name(request.getName())
                .description(request.getDescription())
                .bucketName(bucketName)
                .tenantId(tenantId)
                .build();

        return toResponse(applicationRepository.save(app));
    }

    public List<ApplicationResponse> listAll() {
        return applicationRepository.findByTenantIdAndActiveTrue(TenantContext.getTenant())
                .stream().map(this::toResponse).toList();
    }

    public ApplicationResponse getByName(String name) {
        return toResponse(findByName(name));
    }

    public ApplicationResponse update(Long id, ApplicationRequest request) {
        Application app = applicationRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Application not found: " + id));
        app.setDescription(request.getDescription());
        return toResponse(applicationRepository.save(app));
    }

    public void deactivate(Long id) {
        Application app = applicationRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Application not found: " + id));
        app.setActive(false);
        applicationRepository.save(app);
    }

    public AppStats getStats(String appName) {
        String tenantId = TenantContext.getTenant();
        return AppStats.builder()
                .applicationName(appName)
                .totalFiles(fileRepo.countByTenantIdAndApplicationNameAndDeletedFalse(tenantId, appName))
                .pdfCount(fileRepo.countPdfByTenantAndApp(tenantId, appName))
                .docCount(fileRepo.countDocByTenantAndApp(tenantId, appName))
                .excelCount(fileRepo.countExcelByTenantAndApp(tenantId, appName))
                .build();
    }

    private Application findByName(String name) {
        return applicationRepository.findByNameAndTenantIdAndActiveTrue(name, TenantContext.getTenant())
                .orElseThrow(() -> new RuntimeException("Application not found: " + name));
    }

    private ApplicationResponse toResponse(Application app) {
        return ApplicationResponse.builder()
                .id(app.getId())
                .name(app.getName())
                .description(app.getDescription())
                .bucketName(app.getBucketName())
                .active(app.isActive())
                .createdAt(app.getCreatedAt())
                .build();
    }
}
