package com.dms.dto;

import lombok.*;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class AppStats {
    private String applicationName;
    private long totalFiles;
    private long pdfCount;
    private long docCount;
    private long excelCount;
}
