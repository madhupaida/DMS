package com.dms.controller;

import com.dms.dto.*;
import com.dms.service.FileService;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.InputStreamResource;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * File endpoints — tenant-scoped via TenantFilter, rate-limited via Resilience4j.
 *
 * NFR: Upload endpoints capped at 10 req/60s per instance.
 *      Download endpoints capped at 50 req/60s per instance.
 */
@RestController
@RequestMapping("/api/files")
@RequiredArgsConstructor
public class FileController {

    private final FileService fileService;

    // ── Upload ─────────────────────────────────────────────────────────────────

    @PostMapping("/upload")
    @RateLimiter(name = "upload")
    public ResponseEntity<FileResponse> uploadSingle(
            @RequestParam("files") MultipartFile file,
            @RequestParam("applicationName") String applicationName,
            @RequestParam("bucketName") String bucketName,
            @RequestParam(value = "fileCategory", defaultValue = "") String fileCategory,
            @RequestParam(value = "folderPath", defaultValue = "") String folderPath,
            @RequestParam(value = "replaceFile", defaultValue = "false") boolean replaceFile,
            @RequestParam(value = "tag", defaultValue = "") String tag,
            @RequestParam(value = "entityType", defaultValue = "") String entityType,
            @AuthenticationPrincipal UserDetails user
    ) {
        FileResponse response = fileService.uploadSingle(file, applicationName, bucketName,
                fileCategory, folderPath, replaceFile, tag, entityType, user.getUsername());
        return ResponseEntity.ok(response);
    }

    @PostMapping("/upload/bulk")
    @RateLimiter(name = "upload")
    public ResponseEntity<List<FileResponse>> uploadBulk(
            @RequestParam("files") MultipartFile[] files,
            @RequestParam("applicationName") String applicationName,
            @RequestParam("bucketName") String bucketName,
            @RequestParam(value = "fileCategory", defaultValue = "") String fileCategory,
            @RequestParam(value = "folderPath", defaultValue = "") String folderPath,
            @RequestParam(value = "replaceFile", defaultValue = "false") boolean replaceFile,
            @RequestParam(value = "tag", defaultValue = "") String tag,
            @RequestParam(value = "entityType", defaultValue = "") String entityType,
            @AuthenticationPrincipal UserDetails user
    ) {
        List<FileResponse> responses = fileService.uploadBulk(files, applicationName, bucketName,
                fileCategory, folderPath, replaceFile, tag, entityType, user.getUsername());
        return ResponseEntity.ok(responses);
    }

    // ── Download ───────────────────────────────────────────────────────────────

    @GetMapping("/download/{uuid}")
    @RateLimiter(name = "download")
    public ResponseEntity<InputStreamResource> downloadByUuid(@PathVariable String uuid) {
        FileResponse meta   = fileService.getByUuid(uuid);
        InputStream  stream = fileService.downloadByUuid(uuid);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + meta.getOriginalName() + "\"")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(new InputStreamResource(stream));
    }

    @PostMapping("/download/bulk")
    @RateLimiter(name = "download")
    public ResponseEntity<byte[]> downloadBulk(@RequestBody BulkRequest request) throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(baos)) {
            for (String uuid : request.getUuids()) {
                try {
                    FileResponse meta   = fileService.getByUuid(uuid);
                    InputStream  stream = fileService.downloadByUuid(uuid);
                    zos.putNextEntry(new ZipEntry(meta.getOriginalName()));
                    stream.transferTo(zos);
                    zos.closeEntry();
                } catch (Exception e) { /* skip inaccessible files */ }
            }
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"dms-bulk-download.zip\"")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(baos.toByteArray());
    }

    // ── List / Query ───────────────────────────────────────────────────────────

    @GetMapping("/application/{applicationName}")
    public ResponseEntity<Page<FileResponse>> listByApplication(
            @PathVariable String applicationName,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String keyword) {
        return ResponseEntity.ok(fileService.listByApplication(applicationName, page, size, keyword));
    }

    @GetMapping("/application/{applicationName}/folder")
    public ResponseEntity<Page<FileResponse>> listByFolder(
            @PathVariable String applicationName,
            @RequestParam String folderPath,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(fileService.listByFolder(applicationName, folderPath, page, size));
    }

    @GetMapping("/bucket/{bucketName}")
    public ResponseEntity<Page<FileResponse>> listByBucket(
            @PathVariable String bucketName,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(fileService.listByBucket(bucketName, page, size));
    }

    @GetMapping("/recent")
    public ResponseEntity<Page<FileResponse>> getRecent(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(fileService.getRecent(page, size));
    }

    @GetMapping("/pinned")
    public ResponseEntity<List<FileResponse>> getPinned() {
        return ResponseEntity.ok(fileService.getPinned());
    }

    @GetMapping("/recycle-bin")
    public ResponseEntity<Page<FileResponse>> getDeleted(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(fileService.getDeleted(page, size));
    }

    @GetMapping("/starred")
    public ResponseEntity<Page<FileResponse>> getStarred(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(fileService.getStarred(page, size));
    }

    @GetMapping("/stats/dashboard")
    public ResponseEntity<DashboardStats> getDashboardStats() {
        return ResponseEntity.ok(fileService.getDashboardStats());
    }

    @GetMapping("/{uuid}")
    public ResponseEntity<FileResponse> getByUuid(@PathVariable String uuid) {
        return ResponseEntity.ok(fileService.getByUuid(uuid));
    }

    @GetMapping("/{uuid}/presigned-url")
    public ResponseEntity<PresignedUrlResponse> getPresignedUrl(@PathVariable String uuid) {
        return ResponseEntity.ok(fileService.getPresignedUrl(uuid));
    }

    // ── File Actions ───────────────────────────────────────────────────────────

    @DeleteMapping("/{uuid}")
    public ResponseEntity<Void> softDelete(@PathVariable String uuid) {
        fileService.softDelete(uuid);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/delete/bulk")
    public ResponseEntity<Void> bulkDelete(@RequestBody BulkRequest request) {
        fileService.bulkDelete(request.getUuids());
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{uuid}/restore")
    public ResponseEntity<FileResponse> restore(@PathVariable String uuid) {
        return ResponseEntity.ok(fileService.restore(uuid));
    }

    @PatchMapping("/{uuid}/pin")
    public ResponseEntity<FileResponse> togglePin(@PathVariable String uuid) {
        return ResponseEntity.ok(fileService.togglePin(uuid));
    }

    @PatchMapping("/{uuid}/star")
    public ResponseEntity<FileResponse> toggleStar(@PathVariable String uuid) {
        return ResponseEntity.ok(fileService.toggleStar(uuid));
    }
}
