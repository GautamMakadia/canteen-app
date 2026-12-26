package com.botmg3002.canteen.controller;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.botmg3002.canteen.model.Image;
import com.botmg3002.canteen.repository.ImageRepository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ImageControllerTest {

    @TempDir
    Path tempDir;

    @Mock
    private ImageRepository imageRepository;

    private ImageController imageController;

    @BeforeEach
    void setUp() {
        imageController = new ImageController(imageRepository, tempDir);
    }

    @Test
    void getImageBlocksPathTraversal() throws Exception {
        Path secret = tempDir.getParent().resolve("secret-" + System.nanoTime() + ".txt");
        Files.writeString(secret, "sensitive");
        try {
            Image image = new Image(1L, "../" + secret.getFileName());
            when(imageRepository.findById(1L)).thenReturn(Optional.of(image));

            ResponseEntity<Resource> response = imageController.getImage(1L);
            assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        } finally {
            Files.deleteIfExists(secret);
        }
    }

    @Test
    void uploadImageRejectsEmptyFile() {
        MockMultipartFile file = new MockMultipartFile("file", "empty.png", "image/png", new byte[0]);
        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class, () -> imageController.uploadImage(file));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void uploadImageRejectsUnsupportedContentType() {
        MockMultipartFile file = new MockMultipartFile("file", "script.sh", "text/plain", "echo hi".getBytes());
        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class, () -> imageController.uploadImage(file));
        assertEquals(HttpStatus.UNSUPPORTED_MEDIA_TYPE, ex.getStatusCode());
    }

    @Test
    void uploadAndServeImageUsesInlineDisposition() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "coffee.png", "image/png", new byte[]{1, 2, 3});
        Image[] stored = new Image[1];
        when(imageRepository.save(any(Image.class))).thenAnswer(inv -> {
            Image img = inv.getArgument(0);
            img.setId(5L);
            stored[0] = img;
            return img;
        });

        ResponseEntity<Void> uploadResponse = imageController.uploadImage(file);
        assertEquals(HttpStatus.CREATED, uploadResponse.getStatusCode());
        assertEquals("/image/5", uploadResponse.getHeaders().getLocation().toString());

        when(imageRepository.findById(5L)).thenReturn(Optional.of(stored[0]));
        ResponseEntity<Resource> download = imageController.getImage(5L);
        assertEquals(HttpStatus.OK, download.getStatusCode());
        String disposition = download.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION);
        assertTrue(disposition != null && disposition.startsWith("inline;"));
    }
}
