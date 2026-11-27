package com.iqac.audit.service.user;

import com.iqac.audit.entity.user.User;
import com.iqac.audit.repository.user.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Base64;
import java.util.List;
import java.util.Optional;

@Service
public class ProfileImageService {

    private static final List<String> ALLOWED_IMAGE_EXT = List.of("jpg", "jpeg", "png", "webp");
    private static final long MAX_AVATAR_SIZE = 5L * 1024 * 1024; // 5 MB

    @Value("${iqac.upload.dir:uploads}")
    private String uploadDir;

    @Autowired
    private UserRepository userRepository;

    public User uploadProfileImage(Long userId, MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("No file provided.");
        }
        if (file.getSize() > MAX_AVATAR_SIZE) {
            throw new IllegalArgumentException("Profile image exceeds maximum allowed size of 5MB.");
        }

        String rawName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "avatar.png";
        String originalFilename = StringUtils.cleanPath(rawName);
        String ext = "";
        if (originalFilename.contains(".")) {
            ext = originalFilename.substring(originalFilename.lastIndexOf('.') + 1).toLowerCase();
        }
        if (!ALLOWED_IMAGE_EXT.contains(ext)) {
            throw new IllegalArgumentException("Unsupported image format. Allowed: " + ALLOWED_IMAGE_EXT);
        }

        Optional<User> userOpt = userRepository.findById(userId);
        if (userOpt.isEmpty()) {
            throw new IllegalArgumentException("User not found with ID: " + userId);
        }
        User user = userOpt.get();

        String storedFilename = "profile_" + userId + "_" + System.currentTimeMillis() + "_" + originalFilename;

        Path profileFolder = Paths.get(uploadDir, "profiles");
        Files.createDirectories(profileFolder);

        Path targetPath = profileFolder.resolve(storedFilename);
        Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);

        String mimeType = file.getContentType() != null && !file.getContentType().isBlank()
                ? file.getContentType() : "image/" + ext;
        String base64Image = "data:" + mimeType + ";base64," + Base64.getEncoder().encodeToString(file.getBytes());
        user.setProfileImageBase64(base64Image);
        return userRepository.save(user);
    }

    public Path loadProfileImage(String filename) {
        return Paths.get(uploadDir, "profiles", filename);
    }
}
