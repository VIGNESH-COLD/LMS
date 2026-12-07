package com.lms.controller;

import com.lms.config.JwtAuthFilter;
import com.lms.config.JwtUtil;
import com.lms.config.SecurityConfig;
import com.lms.repository.UserRepository;
import com.lms.service.FileService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.io.IOException;
import java.nio.file.NoSuchFileException;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = FileController.class)
@Import({SecurityConfig.class, JwtAuthFilter.class, JwtUtil.class, GlobalExceptionHandler.class})
@ActiveProfiles("test")
class FileControllerWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private FileService fileService;

    @MockitoBean
    private UserRepository userRepository;

    private static Resource namedResource(String filename, byte[] content) {
        return new ByteArrayResource(content) {
            @Override
            public String getFilename() {
                return filename;
            }
        };
    }

    @Test
    void download_pdf_setsInlineDispositionCacheControlAndNosniff() throws Exception {
        when(fileService.loadFileAsResource("notes.pdf"))
                .thenReturn(namedResource("notes.pdf", "%PDF-1.4".getBytes()));

        mockMvc.perform(get("/api/files/notes.pdf"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, "application/pdf"))
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, containsString("max-age=86400")))
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, containsString("private")))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"notes.pdf\""));
    }

    @Test
    void download_image_setsInlineDisposition() throws Exception {
        when(fileService.loadFileAsResource("diagram.png"))
                .thenReturn(namedResource("diagram.png", new byte[]{1, 2, 3}));

        mockMvc.perform(get("/api/files/diagram.png"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, "image/png"))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"diagram.png\""));
    }

    @Test
    void download_nonPreviewableFile_setsAttachmentDisposition() throws Exception {
        when(fileService.loadFileAsResource("bundle.zip"))
                .thenReturn(namedResource("bundle.zip", new byte[]{80, 75, 3, 4}));

        mockMvc.perform(get("/api/files/bundle.zip"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"bundle.zip\""));
    }

    @Test
    void download_mapsExceptionsToExpectedHttpStatuses() throws Exception {
        when(fileService.loadFileAsResource("bad-name"))
                .thenThrow(new IllegalArgumentException("Invalid file name"));
        when(fileService.loadFileAsResource("escape"))
                .thenThrow(new SecurityException("Access denied: invalid file path"));
        when(fileService.loadFileAsResource("missing.pdf"))
                .thenThrow(new NoSuchFileException("File not found"));
        when(fileService.loadFileAsResource("broken.pdf"))
                .thenThrow(new IOException("Disk read failure"));

        mockMvc.perform(get("/api/files/bad-name"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/files/escape"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/files/missing.pdf"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/files/broken.pdf"))
                .andExpect(status().isInternalServerError());
    }

    @Test
    void upload_unauthenticated_returnsForbidden() throws Exception {
        mockMvc.perform(multipart("/api/files/upload")
                        .file("file", "content".getBytes()))
                .andExpect(status().isForbidden());
    }
}
