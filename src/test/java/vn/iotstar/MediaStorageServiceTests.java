package vn.iotstar;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.Resource;
import org.springframework.mock.web.MockMultipartFile;
import vn.iotstar.service.MediaStorageService;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MediaStorageServiceTests {

    @TempDir
    Path tempDir;

    private byte[] createValidPngBytes() throws Exception {
        BufferedImage img = new BufferedImage(12, 12, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(img, "png", baos);
        return baos.toByteArray();
    }

    @Test
    void storesAndLoadsValidProductAndSupportPng() throws Exception {
        MediaStorageService storage = new MediaStorageService(tempDir.toString());
        MockMultipartFile file = new MockMultipartFile("file", "sample.png", "image/png", createValidPngBytes());

        MediaStorageService.StoredMedia productMedia = storage.storeProductImage(file);
        assertThat(productMedia.publicUrl()).startsWith("/api/media/products/");
        Resource loadedProduct = storage.loadProductImage(productMedia.fileName());
        assertThat(loadedProduct.exists()).isTrue();

        MediaStorageService.StoredMedia supportMedia = storage.storeSupportImage("ROOM-ABC123", file);
        assertThat(supportMedia.publicUrl()).startsWith("/api/media/support/ROOM-ABC123/");
        Resource loadedSupport = storage.loadSupportImage("ROOM-ABC123", supportMedia.fileName());
        assertThat(loadedSupport.exists()).isTrue();
    }

    @Test
    void rejectsSpoofedMimeTypeAndPathTraversal() {
        MediaStorageService storage = new MediaStorageService(tempDir.toString());
        MockMultipartFile fakePng = new MockMultipartFile("file", "evil.png", "image/png", "not-a-png-file".getBytes());

        assertThatThrownBy(() -> storage.storeSupportImage("ROOM-1", fakePng))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("không khớp");

        assertThatThrownBy(() -> storage.loadProductImage("../secret.txt"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
