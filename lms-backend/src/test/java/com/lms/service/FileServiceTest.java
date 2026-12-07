package com.lms.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.Resource;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class FileServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void loadFileAsResource_loadsExistingFileAndBlocksTraversal() throws Exception {
        FileService fileService = new FileService();
        ReflectionTestUtils.setField(fileService, "uploadDir", tempDir.toString());

        Path file = tempDir.resolve("test-doc.pdf");
        Files.writeString(file, "hello pdf");

        Resource resource = fileService.loadFileAsResource("test-doc.pdf");
        assertTrue(resource.exists());
        assertTrue(resource.isReadable());

        assertThrows(IllegalArgumentException.class, () -> fileService.loadFileAsResource("../secret.txt"));
        assertThrows(NoSuchFileException.class, () -> fileService.loadFileAsResource("missing.pdf"));
    }
}
