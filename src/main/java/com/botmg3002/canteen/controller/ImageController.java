package com.botmg3002.canteen.controller;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.botmg3002.canteen.model.Image;
import com.botmg3002.canteen.repository.ImageRepository;

@RestController
@RequestMapping("/image")
public class ImageController {

    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of("image/png", "image/jpeg", "image/webp");

    private final ImageRepository imageRepository;
    private final Path uploadDir;

    public ImageController(
            ImageRepository imageRepository,
            @Value("${app.upload.dir:./images}") Path uploadDir) {
        this.imageRepository = imageRepository;
        this.uploadDir = uploadDir;
    }

    @GetMapping("/{id}")
    public ResponseEntity<Resource> getImage(@PathVariable Long id) throws IOException {
        Image img = imageRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Image not found"));

        Path baseDir = uploadDir.toAbsolutePath().normalize();
        Path filePath = baseDir.resolve(img.getImageUrl()).normalize();
        if (!filePath.startsWith(baseDir) || !Files.exists(filePath)) {
            return ResponseEntity.notFound().build();
        }

        String contentType = Optional.ofNullable(Files.probeContentType(filePath))
                .orElse(MediaType.APPLICATION_OCTET_STREAM_VALUE);

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + filePath.getFileName() + "\"")
                .body(new UrlResource(filePath.toUri()));
    }

    @PreAuthorize("hasRole('CANTEEN_STAFF')")
    @PostMapping
    public ResponseEntity<Void> uploadImage(@RequestParam MultipartFile file) throws IOException {
        if (file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "File must not be empty");
        }

        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType)) {
            throw new ResponseStatusException(
                    HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Only PNG, JPEG, and WebP images are allowed");
        }

        Path baseDir = uploadDir.toAbsolutePath().normalize();
        Files.createDirectories(baseDir);

        String originalName = StringUtils.cleanPath(Objects.requireNonNullElse(file.getOriginalFilename(), "upload"));
        String ext = StringUtils.getFilenameExtension(originalName);
        String storedName = UUID.randomUUID() + (ext != null ? "." + ext.toLowerCase() : "");
        Path targetPath = baseDir.resolve(storedName).normalize();
        if (!targetPath.startsWith(baseDir)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid file name");
        }

        try (InputStream in = file.getInputStream()) {
            Files.copy(in, targetPath);
        }

        Image image = new Image();
        image.setImageUrl(storedName);
        image = imageRepository.save(image);
        return ResponseEntity.created(URI.create("/image/" + image.getId())).build();
    }
}
