package com.iqac.audit.controller.file;

import com.iqac.audit.entity.file.AcademicFile;
import com.iqac.audit.entity.file.DepartmentFile;
import com.iqac.audit.entity.user.Faculty;
import com.iqac.audit.entity.user.Hod;
import com.iqac.audit.repository.file.AcademicFileRepository;
import com.iqac.audit.repository.file.DepartmentFileRepository;
import com.iqac.audit.repository.user.FacultyRepository;
import com.iqac.audit.repository.user.HodRepository;
import com.iqac.audit.service.file.FileStorageService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import java.nio.file.Path;
import java.util.Collections;
import java.util.Optional;

@CrossOrigin(origins = "*", maxAge = 3600)
@RestController
@RequestMapping("/api/files")
public class FileDownloadController {

    @Autowired
    private AcademicFileRepository academicFileRepository;

    @Autowired
    private DepartmentFileRepository departmentFileRepository;

    @Autowired
    private FacultyRepository facultyRepository;

    @Autowired
    private HodRepository hodRepository;

    @Autowired
    private FileStorageService fileStorageService;

    @Autowired
    private com.iqac.audit.service.audit.AuditLogService auditLogService;

    private boolean isAuthorizedForFile(String fileDept, Long facultyId) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) return false;

        boolean isDirector = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_DIRECTOR"));
        if (isDirector) return true;

        boolean isInvigilator = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_INVIGILATOR"));
        if (isInvigilator) return true;

        String username = auth.getName();

        Optional<Hod> hodOpt = hodRepository.findByUsernameOrEmail(username);
        if (hodOpt.isPresent() && hodOpt.get().getDepartment() != null) {
            return hodOpt.get().getDepartment().getCode().equalsIgnoreCase(fileDept);
        }

        Optional<Faculty> facOpt = facultyRepository.findByUsernameOrEmail(username);
        if (facOpt.isPresent()) {
            Faculty fac = facOpt.get();
            if (facultyId != null && fac.getId().equals(facultyId)) return true;
            if (fac.getDepartment() != null) {
                return fac.getDepartment().getCode().equalsIgnoreCase(fileDept);
            }
        }

        return false;
    }

    @GetMapping("/download/academic/{id}")
    public ResponseEntity<?> downloadAcademicFile(@PathVariable Long id) {
        Optional<AcademicFile> fileOpt = academicFileRepository.findById(id);
        if (fileOpt.isEmpty()) {
            return ResponseEntity.status(404).body(Collections.singletonMap("message", "File is unavailable."));
        }

        AcademicFile cf = fileOpt.get();
        if (!isAuthorizedForFile(cf.getDepartment(), cf.getFaculty() != null ? cf.getFaculty().getId() : null)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Collections.singletonMap("message", "Access denied: You are not authorized to download this file."));
        }

        try {
            Path path = fileStorageService.loadFile(cf.getFilePath());
            Resource resource = new UrlResource(path.toUri());

            if (resource.exists() && resource.isReadable()) {
                auditLogService.log("DOWNLOAD_FILE", cf.getFileName(), null, "Academic file downloaded");
                return ResponseEntity.ok()
                        .contentType(MediaType.APPLICATION_OCTET_STREAM)
                        .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + cf.getFileName() + "\"")
                        .body(resource);
            } else {
                return ResponseEntity.status(404).body(Collections.singletonMap("message", "File is unavailable."));
            }
        } catch (Exception e) {
            return ResponseEntity.status(404).body(Collections.singletonMap("message", "File is unavailable."));
        }
    }

    @GetMapping("/download/department/{id}")
    public ResponseEntity<?> downloadDepartmentFile(@PathVariable Long id) {
        Optional<DepartmentFile> fileOpt = departmentFileRepository.findById(id);
        if (fileOpt.isEmpty()) {
            return ResponseEntity.status(404).body(Collections.singletonMap("message", "File is unavailable."));
        }

        DepartmentFile df = fileOpt.get();
        if (!isAuthorizedForFile(df.getDepartment(), df.getFaculty() != null ? df.getFaculty().getId() : null)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Collections.singletonMap("message", "Access denied: You are not authorized to download this file."));
        }

        try {
            Path path = fileStorageService.loadFile(df.getFilePath());
            Resource resource = new UrlResource(path.toUri());

            if (resource.exists() && resource.isReadable()) {
                auditLogService.log("DOWNLOAD_FILE", df.getFileName(), null, "Department file downloaded");
                return ResponseEntity.ok()
                        .contentType(MediaType.APPLICATION_OCTET_STREAM)
                        .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + df.getFileName() + "\"")
                        .body(resource);
            } else {
                return ResponseEntity.status(404).body(Collections.singletonMap("message", "File is unavailable."));
            }
        } catch (Exception e) {
            return ResponseEntity.status(404).body(Collections.singletonMap("message", "File is unavailable."));
        }
    }

    @GetMapping("/view/academic/{id}")
    public ResponseEntity<?> viewAcademicFile(@PathVariable Long id) {
        Optional<AcademicFile> fileOpt = academicFileRepository.findById(id);
        if (fileOpt.isEmpty()) {
            return ResponseEntity.status(404).body(Collections.singletonMap("message", "File is unavailable."));
        }

        AcademicFile cf = fileOpt.get();
        if (!isAuthorizedForFile(cf.getDepartment(), cf.getFaculty() != null ? cf.getFaculty().getId() : null)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Collections.singletonMap("message", "Access denied: You are not authorized to view this file."));
        }

        try {
            Path path = fileStorageService.loadFile(cf.getFilePath());
            Resource resource = new UrlResource(path.toUri());

            if (resource.exists() && resource.isReadable()) {
                MediaType mediaType = MediaType.APPLICATION_OCTET_STREAM;
                if ("PDF".equalsIgnoreCase(cf.getFileType())) {
                    mediaType = MediaType.APPLICATION_PDF;
                }
                return ResponseEntity.ok()
                        .contentType(mediaType)
                        .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + cf.getFileName() + "\"")
                        .body(resource);
            } else {
                return ResponseEntity.status(404).body(Collections.singletonMap("message", "File is unavailable."));
            }
        } catch (Exception e) {
            return ResponseEntity.status(404).body(Collections.singletonMap("message", "File is unavailable."));
        }
    }

    @GetMapping("/view/department/{id}")
    public ResponseEntity<?> viewDepartmentFile(@PathVariable Long id) {
        Optional<DepartmentFile> fileOpt = departmentFileRepository.findById(id);
        if (fileOpt.isEmpty()) {
            return ResponseEntity.status(404).body(Collections.singletonMap("message", "File is unavailable."));
        }

        DepartmentFile df = fileOpt.get();
        if (!isAuthorizedForFile(df.getDepartment(), df.getFaculty() != null ? df.getFaculty().getId() : null)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Collections.singletonMap("message", "Access denied: You are not authorized to view this file."));
        }

        try {
            Path path = fileStorageService.loadFile(df.getFilePath());
            Resource resource = new UrlResource(path.toUri());

            if (resource.exists() && resource.isReadable()) {
                MediaType mediaType = MediaType.APPLICATION_OCTET_STREAM;
                if ("PDF".equalsIgnoreCase(df.getFileType())) {
                    mediaType = MediaType.APPLICATION_PDF;
                }
                return ResponseEntity.ok()
                        .contentType(mediaType)
                        .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + df.getFileName() + "\"")
                        .body(resource);
            } else {
                return ResponseEntity.status(404).body(Collections.singletonMap("message", "File is unavailable."));
            }
        } catch (Exception e) {
            return ResponseEntity.status(404).body(Collections.singletonMap("message", "File is unavailable."));
        }
    }
}