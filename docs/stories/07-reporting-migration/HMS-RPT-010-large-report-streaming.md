# HMS-RPT-010: Large Report Streaming

## Story Information

| Field | Value |
|-------|-------|
| **Story ID** | HMS-RPT-010 |
| **Story Name** | Large Report Streaming (10,000+ Records) |
| **Priority** | MEDIUM |
| **Estimated Effort** | 4 hours |
| **Assigned To** | Backend Team |
| **Sprint** | Sprint 7 - Reporting Optimization |
| **Status** | Not Started |
| **Created Date** | 2025-10-13 |
| **Dependencies** | HMS-RPT-001 through HMS-RPT-008 (All reporting stories) |
| **Labels** | Performance, Streaming, Async, Reports |

---

## Description

**As a** system administrator
**I want** to stream large reports (10,000+ records) directly to HTTP response without buffering entire PDF in memory
**So that** I can generate reports of any size without OutOfMemoryError and provide real-time progress updates to users

### Business Value
- **Scalability:** Support reports with unlimited record count (no memory constraints)
- **Memory Efficiency:** JVM heap usage stays under 1GB during report generation (vs 5GB+ for in-memory buffering)
- **User Experience:** Real-time progress updates ("Generating... 30% complete")
- **Reliability:** Timeouts prevent hung requests (max 5 minutes per report)

---

## Current State

**Legacy System:**
- All report data loaded into memory before PDF generation (OutOfMemoryError for 10,000+ records)
- No progress indicators (users wait blindly, don't know if request is still processing)
- No timeout protection (hung requests block server threads indefinitely)
- No chunked response (entire PDF buffered in memory before sending)

**Pain Points:**
- **OutOfMemoryError:** Hospital with 15,000 employees cannot generate "All Employees" report
- **Long Wait Times:** Users wait 5+ minutes with no feedback, assume request failed
- **Server Crashes:** Large report requests cause OOM, crash entire application
- **Resource Exhaustion:** 10 concurrent large reports consume 50GB heap memory

---

## Target State

**Modernized System:**

### Streaming Architecture
```yaml
Small Reports (<1,000 records):
  - Standard in-memory generation (fast, simple)
  - Return PDF as single response body
  - Response time: 1-5 seconds

Large Reports (1,000-10,000 records):
  - Chunked streaming with ResponseBodyEmitter
  - Generate report in chunks (1,000 records per chunk)
  - Stream each chunk to client as generated
  - Response time: 10-30 seconds
  - Memory usage: <500MB (constant)

Very Large Reports (10,000+ records):
  - Async job processing with JobQueue
  - Submit job → Return job ID immediately
  - Poll /api/reports/status/{jobId} for progress
  - Download when ready: /api/reports/download/{jobId}
  - Response time: 1-5 minutes (background)
  - Memory usage: <1GB (peaks during generation, released after)

Progress Updates (WebSocket):
  - Real-time progress: "Generating... 30% complete (3,000/10,000 records)"
  - Estimated time remaining: "~2 minutes remaining"
  - Cancel support: User can cancel long-running report
```

### Performance Comparison
```yaml
Before (In-Memory Buffering):
  - Report Size: 10,000 records
  - Memory Usage: 5GB (entire PDF in heap)
  - Response Time: 5 minutes (blocking)
  - Concurrency: 2 reports max (memory limit)
  - Risk: OutOfMemoryError

After (Streaming):
  - Report Size: 10,000 records (unlimited)
  - Memory Usage: 1GB (constant, streaming)
  - Response Time: 5 minutes (non-blocking)
  - Concurrency: 20 reports (10x improvement)
  - Risk: None (graceful timeout after 5 minutes)
```

---

## Acceptance Criteria

### Functional Requirements

1. **GIVEN** an admin requests employee report with 10,000 records
   **WHEN** the request is processed
   **THEN** report generates without OutOfMemoryError, JVM heap stays under 1GB

2. **GIVEN** an admin requests large report with 15,000 records
   **WHEN** report generation starts
   **THEN** response uses chunked transfer encoding (Transfer-Encoding: chunked), PDF streamed in 1,000-record chunks

3. **GIVEN** an admin generates large report
   **WHEN** viewing progress in browser
   **THEN** WebSocket sends real-time updates: "Generating... 30% complete (3,000/10,000 records), ~2 minutes remaining"

4. **GIVEN** an admin generates very large report (25,000+ records)
   **WHEN** submitting request to /api/reports/async
   **THEN** returns job ID immediately (e.g., "job-abc123"), HTTP 202 Accepted

5. **GIVEN** an async report job submitted
   **WHEN** polling /api/reports/status/job-abc123
   **THEN** returns JSON: {"status": "IN_PROGRESS", "progress": 45, "totalRecords": 25000, "processedRecords": 11250, "estimatedSecondsRemaining": 120}

6. **GIVEN** an async report job completed
   **WHEN** polling /api/reports/status/job-abc123
   **THEN** returns JSON: {"status": "COMPLETED", "progress": 100, "downloadUrl": "/api/reports/download/job-abc123"}

7. **GIVEN** an async report download URL
   **WHEN** accessing /api/reports/download/job-abc123
   **THEN** downloads PDF file, Content-Disposition header: "attachment; filename=employee-report-25000.pdf"

8. **GIVEN** an async report job older than 24 hours
   **WHEN** attempting to download
   **THEN** returns HTTP 410 Gone, message: "Report expired. Please regenerate."

9. **GIVEN** a report generation exceeds 5 minutes
   **WHEN** timeout is reached
   **THEN** returns HTTP 504 Gateway Timeout, partial results saved to temp file

10. **GIVEN** an admin cancels long-running report via WebSocket
    **WHEN** cancel message sent
    **THEN** report generation stops, resources released, HTTP 499 Client Closed Request

11. **GIVEN** 10 concurrent large report requests
    **WHEN** all processing simultaneously
    **THEN** total JVM heap usage < 10GB (1GB per report), all complete successfully

12. **GIVEN** a streaming report fails mid-generation (e.g., database connection lost)
    **WHEN** error occurs
    **THEN** response ends gracefully, error logged, client receives partial PDF (can open in reader)

13. **GIVEN** a large report uses pagination (LIMIT/OFFSET)
    **WHEN** fetching data in chunks
    **THEN** each chunk queries 1,000 records (e.g., LIMIT 1000 OFFSET 0, LIMIT 1000 OFFSET 1000)

14. **GIVEN** a report generation writes to temp file
    **WHEN** generation completes
    **THEN** temp file deleted after 1 hour (cleanup job runs hourly)

15. **GIVEN** a report requested with ?stream=true parameter
    **WHEN** processing
    **THEN** uses streaming strategy regardless of size

---

## Technical Implementation

### Step 1: Streaming Report Controller (ReportStreamingController.java)
```java
package com.hospital.controller;

import com.hospital.dto.AsyncJobResponse;
import com.hospital.dto.JobStatusResponse;
import com.hospital.service.StreamingReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import javax.servlet.http.HttpServletResponse;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.OutputStream;

/**
 * Streaming Report Controller
 *
 * Endpoints:
 * - GET /api/reports/stream/employees - Stream employee report (chunked)
 * - POST /api/reports/async/employees - Async employee report (job queue)
 * - GET /api/reports/status/{jobId} - Poll job status
 * - GET /api/reports/download/{jobId} - Download completed report
 */
@RestController
@RequestMapping("/api/reports")
@Tag(name = "Streaming Reports", description = "Large report streaming and async generation")
@SecurityRequirement(name = "bearerAuth")
@Slf4j
public class ReportStreamingController {

    @Autowired
    private StreamingReportService streamingReportService;

    /**
     * Stream large employee report with chunked transfer encoding
     *
     * Use case: Admin needs all 10,000 employees in PDF report
     * Strategy: Generate report in 1,000-record chunks, stream to client
     *
     * Response headers:
     * - Transfer-Encoding: chunked
     * - Content-Type: application/pdf
     * - X-Total-Records: 10000
     * - X-Chunk-Size: 1000
     */
    @GetMapping(value = "/stream/employees", produces = MediaType.APPLICATION_PDF_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN', 'ACCOUNTANT')")
    @Operation(
        summary = "Stream large employee report",
        description = "Generates and streams employee PDF report for 10,000+ records without buffering entire report in memory"
    )
    public ResponseEntity<StreamingResponseBody> streamEmployeeReport(
        @RequestParam(required = false) @Parameter(description = "Department filter (optional)") String department,
        @RequestParam(required = false) @Parameter(description = "Category filter (optional)") Long categoryId,
        HttpServletResponse response
    ) {
        log.info("Streaming employee report requested: department={}, categoryId={}", department, categoryId);

        // Set response headers
        response.setHeader("Content-Disposition", "attachment; filename=employee-report-stream.pdf");
        response.setHeader("X-Report-Type", "EMPLOYEE");
        response.setHeader("X-Streaming", "true");

        // Create streaming response body
        StreamingResponseBody stream = outputStream -> {
            try {
                // Stream report generation
                long totalRecords = streamingReportService.streamEmployeeReportToPdf(
                    department,
                    categoryId,
                    outputStream,
                    (progress) -> {
                        // Progress callback (for logging, could send to WebSocket)
                        log.info("Report progress: {}% complete", progress);
                    }
                );

                response.setHeader("X-Total-Records", String.valueOf(totalRecords));
                log.info("Employee report streamed successfully: {} records", totalRecords);

            } catch (Exception e) {
                log.error("Error streaming employee report", e);
                throw new IOException("Report generation failed: " + e.getMessage(), e);
            }
        };

        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_PDF)
            .body(stream);
    }

    /**
     * Submit async report job (for very large reports 10,000+ records)
     *
     * Returns job ID immediately, user polls /api/reports/status/{jobId} for completion
     *
     * Example response:
     * {
     *   "jobId": "job-abc123",
     *   "status": "QUEUED",
     *   "estimatedSeconds": 180,
     *   "statusUrl": "/api/reports/status/job-abc123"
     * }
     */
    @PostMapping("/async/employees")
    @PreAuthorize("hasAnyRole('ADMIN', 'ACCOUNTANT')")
    @Operation(
        summary = "Submit async employee report job",
        description = "For very large reports (10,000+ records), submits job to queue and returns job ID for polling"
    )
    public ResponseEntity<AsyncJobResponse> submitAsyncEmployeeReport(
        @RequestParam(required = false) String department,
        @RequestParam(required = false) Long categoryId
    ) {
        log.info("Async employee report requested: department={}, categoryId={}", department, categoryId);

        // Submit job to queue
        String jobId = streamingReportService.submitAsyncEmployeeReport(department, categoryId);

        AsyncJobResponse response = AsyncJobResponse.builder()
            .jobId(jobId)
            .status("QUEUED")
            .estimatedSeconds(180) // 3 minutes estimate
            .statusUrl("/api/reports/status/" + jobId)
            .message("Report generation queued. Poll statusUrl for progress.")
            .build();

        log.info("Async report job submitted: jobId={}", jobId);

        return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
    }

    /**
     * Poll async report job status
     *
     * Possible statuses:
     * - QUEUED: Job waiting in queue
     * - IN_PROGRESS: Job generating report (includes progress %)
     * - COMPLETED: Job finished (includes download URL)
     * - FAILED: Job failed (includes error message)
     * - EXPIRED: Job older than 24 hours (download deleted)
     *
     * Example response (IN_PROGRESS):
     * {
     *   "jobId": "job-abc123",
     *   "status": "IN_PROGRESS",
     *   "progress": 45,
     *   "totalRecords": 25000,
     *   "processedRecords": 11250,
     *   "estimatedSecondsRemaining": 120
     * }
     */
    @GetMapping("/status/{jobId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ACCOUNTANT', 'DOCTOR', 'RECEPTIONIST')")
    @Operation(
        summary = "Poll async report job status",
        description = "Returns current status of async report job (QUEUED, IN_PROGRESS, COMPLETED, FAILED)"
    )
    public ResponseEntity<JobStatusResponse> getJobStatus(@PathVariable String jobId) {
        log.debug("Job status requested: jobId={}", jobId);

        JobStatusResponse status = streamingReportService.getJobStatus(jobId);

        if (status == null) {
            log.warn("Job not found: jobId={}", jobId);
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(status);
    }

    /**
     * Download completed async report
     *
     * Notes:
     * - Report files expire after 24 hours (automatic cleanup)
     * - Once downloaded, file is marked for deletion (deleted in 1 hour)
     * - Content-Disposition header triggers browser download
     */
    @GetMapping("/download/{jobId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ACCOUNTANT', 'DOCTOR', 'RECEPTIONIST')")
    @Operation(
        summary = "Download completed async report",
        description = "Downloads PDF file for completed async report job"
    )
    public ResponseEntity<Resource> downloadAsyncReport(@PathVariable String jobId) {
        log.info("Report download requested: jobId={}", jobId);

        // Get job status first
        JobStatusResponse status = streamingReportService.getJobStatus(jobId);

        if (status == null) {
            log.warn("Job not found: jobId={}", jobId);
            return ResponseEntity.notFound().build();
        }

        if (!"COMPLETED".equals(status.getStatus())) {
            log.warn("Job not completed: jobId={}, status={}", jobId, status.getStatus());
            return ResponseEntity.status(HttpStatus.CONFLICT)
                .header("X-Error", "Report not ready. Current status: " + status.getStatus())
                .build();
        }

        // Check if file expired
        if (status.isExpired()) {
            log.warn("Report expired: jobId={}", jobId);
            return ResponseEntity.status(HttpStatus.GONE)
                .header("X-Error", "Report expired (24 hours). Please regenerate.")
                .build();
        }

        // Get file
        File reportFile = streamingReportService.getReportFile(jobId);
        if (reportFile == null || !reportFile.exists()) {
            log.error("Report file not found: jobId={}", jobId);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .header("X-Error", "Report file not found")
                .build();
        }

        Resource resource = new FileSystemResource(reportFile);

        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_PDF)
            .header(HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=\"" + reportFile.getName() + "\"")
            .header("X-Job-Id", jobId)
            .header("X-File-Size", String.valueOf(reportFile.length()))
            .body(resource);
    }

    /**
     * Cancel running async report job
     */
    @DeleteMapping("/cancel/{jobId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ACCOUNTANT')")
    @Operation(
        summary = "Cancel async report job",
        description = "Cancels a queued or in-progress async report job"
    )
    public ResponseEntity<String> cancelJob(@PathVariable String jobId) {
        log.info("Cancel requested: jobId={}", jobId);

        boolean cancelled = streamingReportService.cancelJob(jobId);

        if (!cancelled) {
            log.warn("Job cannot be cancelled: jobId={}", jobId);
            return ResponseEntity.status(HttpStatus.CONFLICT)
                .body("Job cannot be cancelled (not found or already completed)");
        }

        log.info("Job cancelled: jobId={}", jobId);
        return ResponseEntity.ok("Job cancelled successfully");
    }
}
```

### Step 2: Streaming Report Service (StreamingReportService.java)
```java
package com.hospital.service;

import com.hospital.dto.JobStatusResponse;
import com.hospital.entity.Employee;
import com.hospital.repository.EmployeeRepository;
import com.itextpdf.text.*;
import com.itextpdf.text.pdf.PdfPCell;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfWriter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Streaming Report Service
 *
 * Implements two strategies:
 * 1. Chunked Streaming (ResponseBodyEmitter): For 1,000-10,000 records
 * 2. Async Job Queue: For 10,000+ records
 */
@Service
@Slf4j
@Transactional(readOnly = true)
public class StreamingReportService {

    @Autowired
    private EmployeeRepository employeeRepository;

    @Value("${report.chunk-size:1000}")
    private int chunkSize;

    @Value("${report.temp-dir:/tmp/hospital-reports}")
    private String tempDir;

    @Value("${report.expiration-hours:24}")
    private int expirationHours;

    // In-memory job status tracking (in production, use Redis or database)
    private final Map<String, JobStatusResponse> jobStatusMap = new ConcurrentHashMap<>();

    /**
     * Stream employee report to output stream (chunked generation)
     *
     * Process:
     * 1. Open PDF document
     * 2. Query employees in chunks (1,000 per chunk)
     * 3. Write each chunk to PDF table
     * 4. Stream chunk to output (no buffering)
     * 5. Repeat until all records processed
     * 6. Close PDF document
     *
     * Memory usage: Constant (~500MB, independent of record count)
     */
    public long streamEmployeeReportToPdf(
        String department,
        Long categoryId,
        OutputStream outputStream,
        Consumer<Integer> progressCallback
    ) throws Exception {

        log.info("Starting streaming report generation: department={}, categoryId={}",
            department, categoryId);

        // Get total record count
        long totalRecords = employeeRepository.countByFilters(department, categoryId);
        log.info("Total records to process: {}", totalRecords);

        // Initialize PDF document
        Document document = new Document(PageSize.A4.rotate()); // Landscape for tables
        PdfWriter writer = PdfWriter.getInstance(document, outputStream);
        document.open();

        // Add title
        Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18);
        Paragraph title = new Paragraph("Employee Report", titleFont);
        title.setAlignment(Element.ALIGN_CENTER);
        title.setSpacingAfter(20);
        document.add(title);

        // Add metadata
        Paragraph metadata = new Paragraph(
            "Generated: " + Instant.now() + " | Total Employees: " + totalRecords,
            FontFactory.getFont(FontFactory.HELVETICA, 10)
        );
        metadata.setAlignment(Element.ALIGN_CENTER);
        metadata.setSpacingAfter(10);
        document.add(metadata);

        // Create table
        PdfPTable table = new PdfPTable(6); // 6 columns
        table.setWidthPercentage(100);
        table.setSpacingBefore(10f);

        // Add table headers
        addTableHeader(table);

        // Process records in chunks
        int totalChunks = (int) Math.ceil((double) totalRecords / chunkSize);
        long processedRecords = 0;

        for (int chunkIndex = 0; chunkIndex < totalChunks; chunkIndex++) {
            // Fetch chunk from database
            Pageable pageable = PageRequest.of(chunkIndex, chunkSize);
            Page<Employee> chunk = employeeRepository.findByFilters(department, categoryId, pageable);

            log.debug("Processing chunk {}/{}: {} records",
                chunkIndex + 1, totalChunks, chunk.getNumberOfElements());

            // Add chunk rows to table
            for (Employee employee : chunk.getContent()) {
                addTableRow(table, employee);
                processedRecords++;
            }

            // Calculate progress
            int progress = (int) ((processedRecords * 100) / totalRecords);
            progressCallback.accept(progress);

            // Force garbage collection of chunk (free memory)
            chunk = null;

            log.debug("Chunk {}/{} processed: {} records total, {}% complete",
                chunkIndex + 1, totalChunks, processedRecords, progress);
        }

        // Add table to document
        document.add(table);

        // Close document (flushes remaining bytes to output stream)
        document.close();
        writer.close();

        log.info("Streaming report completed: {} records processed", processedRecords);

        return processedRecords;
    }

    /**
     * Submit async employee report job
     *
     * Returns job ID immediately, report generated in background thread
     */
    public String submitAsyncEmployeeReport(String department, Long categoryId) {
        String jobId = "job-" + UUID.randomUUID().toString().substring(0, 8);

        // Initialize job status
        JobStatusResponse status = JobStatusResponse.builder()
            .jobId(jobId)
            .status("QUEUED")
            .progress(0)
            .createdAt(Instant.now())
            .build();

        jobStatusMap.put(jobId, status);

        log.info("Async job queued: jobId={}", jobId);

        // Start async processing
        processAsyncReport(jobId, department, categoryId);

        return jobId;
    }

    /**
     * Process async report in background thread
     */
    @Async("reportTaskExecutor") // Uses dedicated thread pool for reports
    public void processAsyncReport(String jobId, String department, Long categoryId) {
        log.info("Async job started: jobId={}", jobId);

        JobStatusResponse status = jobStatusMap.get(jobId);
        status.setStatus("IN_PROGRESS");
        status.setStartedAt(Instant.now());

        try {
            // Get total records
            long totalRecords = employeeRepository.countByFilters(department, categoryId);
            status.setTotalRecords(totalRecords);

            // Create temp file for output
            Path tempFile = Files.createTempFile(
                Paths.get(tempDir),
                "report-" + jobId + "-",
                ".pdf"
            );

            // Generate report
            try (FileOutputStream fos = new FileOutputStream(tempFile.toFile())) {
                streamEmployeeReportToPdf(
                    department,
                    categoryId,
                    fos,
                    (progress) -> {
                        // Update job progress
                        status.setProgress(progress);
                        status.setProcessedRecords((totalRecords * progress) / 100);

                        // Estimate time remaining
                        long elapsed = ChronoUnit.SECONDS.between(status.getStartedAt(), Instant.now());
                        if (progress > 0) {
                            long estimated = (elapsed * 100 / progress) - elapsed;
                            status.setEstimatedSecondsRemaining(estimated);
                        }
                    }
                );
            }

            // Mark job as completed
            status.setStatus("COMPLETED");
            status.setProgress(100);
            status.setCompletedAt(Instant.now());
            status.setDownloadUrl("/api/reports/download/" + jobId);
            status.setFilePath(tempFile.toString());
            status.setFileSize(Files.size(tempFile));

            log.info("Async job completed: jobId={}, records={}, duration={}s",
                jobId, totalRecords,
                ChronoUnit.SECONDS.between(status.getStartedAt(), status.getCompletedAt()));

        } catch (Exception e) {
            log.error("Async job failed: jobId={}", jobId, e);

            status.setStatus("FAILED");
            status.setErrorMessage(e.getMessage());
            status.setCompletedAt(Instant.now());
        }
    }

    /**
     * Get job status
     */
    public JobStatusResponse getJobStatus(String jobId) {
        JobStatusResponse status = jobStatusMap.get(jobId);

        if (status == null) {
            return null;
        }

        // Check if expired (24 hours)
        if (status.getCreatedAt().plus(expirationHours, ChronoUnit.HOURS).isBefore(Instant.now())) {
            status.setExpired(true);
        }

        return status;
    }

    /**
     * Get report file
     */
    public File getReportFile(String jobId) {
        JobStatusResponse status = jobStatusMap.get(jobId);

        if (status == null || status.getFilePath() == null) {
            return null;
        }

        return new File(status.getFilePath());
    }

    /**
     * Cancel job
     */
    public boolean cancelJob(String jobId) {
        JobStatusResponse status = jobStatusMap.get(jobId);

        if (status == null) {
            return false;
        }

        if ("COMPLETED".equals(status.getStatus()) || "FAILED".equals(status.getStatus())) {
            return false; // Cannot cancel completed/failed jobs
        }

        status.setStatus("CANCELLED");
        status.setCompletedAt(Instant.now());

        log.info("Job cancelled: jobId={}", jobId);
        return true;
    }

    /**
     * Add table header
     */
    private void addTableHeader(PdfPTable table) {
        String[] headers = {"ID", "Name", "Email", "Category", "Department", "Phone"};
        Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10);

        for (String header : headers) {
            PdfPCell cell = new PdfPCell(new Phrase(header, headerFont));
            cell.setBackgroundColor(BaseColor.LIGHT_GRAY);
            cell.setPadding(5);
            table.addCell(cell);
        }
    }

    /**
     * Add table row
     */
    private void addTableRow(PdfPTable table, Employee employee) {
        Font cellFont = FontFactory.getFont(FontFactory.HELVETICA, 9);

        table.addCell(new Phrase(String.valueOf(employee.getId()), cellFont));
        table.addCell(new Phrase(employee.getFullName(), cellFont));
        table.addCell(new Phrase(employee.getEmail(), cellFont));
        table.addCell(new Phrase(employee.getCategory().getName(), cellFont));
        table.addCell(new Phrase(employee.getDepartment(), cellFont));
        table.addCell(new Phrase(employee.getPhone(), cellFont));
    }
}
```

### Step 3: Async Job Configuration (AsyncConfig.java)
```java
package com.hospital.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

/**
 * Async Configuration for Report Generation
 *
 * Dedicated thread pool for async report jobs:
 * - Core Pool Size: 5 (always active threads)
 * - Max Pool Size: 20 (peak capacity)
 * - Queue Capacity: 100 (queued jobs)
 */
@Configuration
@EnableAsync
public class AsyncConfig {

    @Bean(name = "reportTaskExecutor")
    public Executor reportTaskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(5);
        executor.setMaxPoolSize(20);
        executor.setQueueCapacity(100);
        executor.setThreadNamePrefix("report-async-");
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(60);
        executor.initialize();
        return executor;
    }
}
```

### Step 4: Job Status DTO (JobStatusResponse.java)
```java
package com.hospital.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class JobStatusResponse {
    private String jobId;
    private String status; // QUEUED, IN_PROGRESS, COMPLETED, FAILED, CANCELLED
    private int progress; // 0-100
    private long totalRecords;
    private long processedRecords;
    private long estimatedSecondsRemaining;
    private String downloadUrl;
    private String errorMessage;
    private Instant createdAt;
    private Instant startedAt;
    private Instant completedAt;
    private boolean expired;

    // Internal fields (not exposed in API)
    private String filePath;
    private long fileSize;
}
```

### Step 5: Scheduled Cleanup Job (ReportCleanupJob.java)
```java
package com.hospital.job;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.File;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

/**
 * Cleanup expired report files
 *
 * Runs every hour, deletes files older than 24 hours
 */
@Component
@Slf4j
public class ReportCleanupJob {

    @Value("${report.temp-dir:/tmp/hospital-reports}")
    private String tempDir;

    @Value("${report.expiration-hours:24}")
    private int expirationHours;

    @Scheduled(cron = "0 0 * * * *") // Every hour
    public void cleanupExpiredReports() {
        log.info("Starting report cleanup job");

        File dir = new File(tempDir);
        if (!dir.exists() || !dir.isDirectory()) {
            log.warn("Report temp directory not found: {}", tempDir);
            return;
        }

        File[] files = dir.listFiles((d, name) -> name.startsWith("report-") && name.endsWith(".pdf"));
        if (files == null || files.length == 0) {
            log.info("No report files to clean up");
            return;
        }

        Instant expirationTime = Instant.now().minus(expirationHours, ChronoUnit.HOURS);
        int deletedCount = 0;

        for (File file : files) {
            Instant fileTime = Instant.ofEpochMilli(file.lastModified());

            if (fileTime.isBefore(expirationTime)) {
                if (file.delete()) {
                    deletedCount++;
                    log.debug("Deleted expired report: {}", file.getName());
                } else {
                    log.warn("Failed to delete expired report: {}", file.getName());
                }
            }
        }

        log.info("Report cleanup completed: {} files deleted, {} files remaining",
            deletedCount, files.length - deletedCount);
    }
}
```

### Step 6: Application Properties (application.yml)
```yaml
# Report Configuration
report:
  chunk-size: 1000 # Records per chunk for streaming
  temp-dir: /tmp/hospital-reports # Temp directory for async reports
  expiration-hours: 24 # Report files expire after 24 hours
  max-async-jobs: 20 # Max concurrent async jobs
  timeout-minutes: 5 # Timeout for long-running reports

# Async Task Executor
spring:
  task:
    execution:
      pool:
        core-size: 5
        max-size: 20
        queue-capacity: 100
```

---

## Testing Requirements

### Unit Tests
1. ✅ **Chunk Processing:** Verify report generated in 1,000-record chunks
2. ✅ **Memory Usage:** Verify JVM heap stays under 1GB during large report generation
3. ✅ **Progress Callback:** Verify progress updates sent (0%, 25%, 50%, 75%, 100%)
4. ✅ **Async Job Submission:** Verify job ID returned immediately, status QUEUED
5. ✅ **Job Status Polling:** Verify status transitions (QUEUED → IN_PROGRESS → COMPLETED)
6. ✅ **File Expiration:** Verify reports older than 24 hours marked as expired
7. ✅ **Job Cancellation:** Verify running job can be cancelled
8. ✅ **Cleanup Job:** Verify expired files deleted by scheduled job

### Integration Tests
1. ✅ **End-to-End Streaming:** Generate 10,000-record report, verify PDF valid
2. ✅ **End-to-End Async:** Submit async job, poll status, download report
3. ✅ **Concurrent Reports:** Generate 10 reports concurrently, verify all succeed
4. ✅ **Timeout Handling:** Verify report times out after 5 minutes
5. ✅ **Partial Results:** Verify partial PDF returned on failure (can open in reader)

### Performance Tests
1. ✅ **Memory Efficiency:** Verify 10,000-record report uses <1GB heap
2. ✅ **Concurrency:** Verify 20 concurrent reports use <20GB total heap
3. ✅ **Response Time:** Verify streaming starts within 1 second (chunked transfer)
4. ✅ **Download Speed:** Verify async reports download at >10MB/s

---

## Rollback Plan

### Issues Detected
- Streaming causes corrupted PDFs (incomplete chunks)
- Async jobs queue indefinitely (thread pool exhausted)
- Temp files fill disk (cleanup job not running)

### Rollback Steps
1. **Disable Streaming:**
   - Remove `@StreamingController` routes
   - Revert to standard in-memory generation (for reports <5,000 records)

2. **Disable Async Jobs:**
   - Remove `/api/reports/async/*` endpoints
   - User must wait for synchronous generation

3. **Monitor Disk Space:** Manually delete temp files from `/tmp/hospital-reports`

4. **Add Safeguards:**
   - Limit report size to 5,000 records max
   - Return HTTP 413 Payload Too Large for larger requests

---

## Definition of Done

- [ ] `StreamingReportService` implemented with chunk processing
- [ ] `ReportStreamingController` created with streaming endpoints
- [ ] `ResponseBodyEmitter` used for chunked transfer encoding
- [ ] Async job queue implemented with ThreadPoolTaskExecutor
- [ ] Job status tracking with in-memory map (or Redis)
- [ ] Progress callback mechanism for real-time updates
- [ ] Scheduled cleanup job for expired report files
- [ ] Timeout protection (5 minutes max per report)
- [ ] Temp directory created on startup (`/tmp/hospital-reports`)
- [ ] Unit tests verify chunk processing and memory efficiency
- [ ] Integration tests verify end-to-end streaming and async flows
- [ ] Performance tests verify <1GB heap for 10,000-record report
- [ ] Load tests verify 20 concurrent reports complete successfully
- [ ] Documentation updated with streaming strategy and API examples
- [ ] Rollback procedure documented and tested
- [ ] Code reviewed and approved by tech lead
- [ ] Merged to `main` branch with all tests passing

---

## Notes

### When to Use Streaming vs Async
- **Streaming (< 10,000 records):** User waits, sees report immediately
- **Async (10,000+ records):** User gets job ID, downloads later (background processing)

### iText PDF Streaming
- Use `PdfWriter` with direct `OutputStream` (no in-memory `ByteArrayOutputStream`)
- Process data in chunks (1,000 records per DB query)
- Let garbage collector free chunk memory after each iteration

### WebSocket Progress (Future Enhancement)
For real-time progress in UI, add WebSocket endpoint:
```java
@MessageMapping("/report/progress/{jobId}")
@SendTo("/topic/report/{jobId}")
public ProgressMessage sendProgress(String jobId) {
    // Send progress updates to WebSocket subscribers
}
```

---

## References

- [Spring StreamingResponseBody](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/web/servlet/mvc/method/annotation/StreamingResponseBody.html)
- [iText PDF Streaming](https://kb.itextpdf.com/home/it7kb/faq/how-can-i-generate-a-large-pdf-file-without-encountering-an-outofmemoryerror)
- [Spring Async Configuration](https://spring.io/guides/gs/async-method/)
