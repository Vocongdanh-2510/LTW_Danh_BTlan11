package vn.iotstar.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;
import java.util.UUID;

@Service
public class MediaStorageService {

    public static final long MAX_FILE_BYTES = 5L * 1024 * 1024; // 5 MB
    public static final long MAX_PIXELS = 16_000_000L;

    private static final Map<String, String> ALLOWED_MIME_TO_EXT = Map.of(
            "image/png", ".png",
            "image/jpeg", ".jpg",
            "image/jpg", ".jpg",
            "image/webp", ".webp",
            "image/gif", ".gif"
    );

    private final Path rootDir;

    public MediaStorageService(@Value("${app.upload-dir:uploads}") String uploadDir) {
        this.rootDir = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    public record StoredMedia(String fileName, String originalName, String mimeType, String publicUrl) {}

    public StoredMedia storeProductImage(MultipartFile file) {
        StoredMedia stored = validateAndStore(file, "products");
        return new StoredMedia(stored.fileName(), stored.originalName(), stored.mimeType(),
                "/api/media/products/" + stored.fileName());
    }

    public StoredMedia storeSupportImage(String roomCode, MultipartFile file) {
        String safeRoom = sanitizeSegment(roomCode);
        StoredMedia stored = validateAndStore(file, "support/" + safeRoom);
        return new StoredMedia(stored.fileName(), stored.originalName(), stored.mimeType(),
                "/api/media/support/" + safeRoom + "/" + stored.fileName());
    }

    public Resource loadProductImage(String fileName) {
        return loadFromSubdir("products", fileName);
    }

    public Resource loadSupportImage(String roomCode, String fileName) {
        return loadFromSubdir("support/" + sanitizeSegment(roomCode), fileName);
    }

    public String detectContentType(Resource resource) {
        try {
            String detected = Files.probeContentType(resource.getFile().toPath());
            return detected != null ? detected : "application/octet-stream";
        } catch (IOException e) {
            return "application/octet-stream";
        }
    }

    private StoredMedia validateAndStore(MultipartFile file, String subDir) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Vui lòng chọn một tệp hình ảnh hợp lệ.");
        }
        if (file.getSize() > MAX_FILE_BYTES) {
            throw new IllegalArgumentException("Kích thước ảnh tối đa là 5 MB.");
        }

        String contentType = file.getContentType() != null ? file.getContentType().toLowerCase() : "";
        String ext = ALLOWED_MIME_TO_EXT.get(contentType);
        if (ext == null) {
            throw new IllegalArgumentException("Chỉ hỗ trợ định dạng ảnh PNG, JPEG, WEBP hoặc GIF.");
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new IllegalStateException("Không thể đọc dữ liệu ảnh tải lên.", e);
        }

        validateImageContent(bytes, contentType);

        String generatedName = UUID.randomUUID() + ext;
        Path targetDir = rootDir.resolve(subDir).normalize();
        if (!targetDir.startsWith(rootDir)) {
            throw new IllegalArgumentException("Đường dẫn lưu trữ không hợp lệ.");
        }

        try {
            Files.createDirectories(targetDir);
            Path targetFile = targetDir.resolve(generatedName).normalize();
            Files.write(targetFile, bytes);
        } catch (IOException e) {
            throw new IllegalStateException("Không thể lưu ảnh lên hệ thống.", e);
        }

        String originalName = file.getOriginalFilename() != null ? file.getOriginalFilename() : generatedName;
        return new StoredMedia(generatedName, originalName, contentType, "");
    }

    private void validateImageContent(byte[] bytes, String contentType) {
        if (!matchesMagicBytes(bytes, contentType)) {
            throw new IllegalArgumentException("Nội dung tệp không khớp với định dạng ảnh khai báo.");
        }
        try {
            BufferedImage img = ImageIO.read(new ByteArrayInputStream(bytes));
            if (img == null && !"image/webp".equals(contentType)) {
                throw new IllegalArgumentException("Tệp tải lên không phải là ảnh hợp lệ.");
            }
            if (img != null) {
                long pixels = (long) img.getWidth() * img.getHeight();
                if (pixels <= 0 || pixels > MAX_PIXELS) {
                    throw new IllegalArgumentException("Độ phân giải ảnh vượt quá giới hạn cho phép (tối đa 16 triệu pixel).");
                }
            }
        } catch (IOException e) {
            throw new IllegalArgumentException("Không thể giải mã nội dung ảnh.", e);
        }
    }

    private boolean matchesMagicBytes(byte[] b, String mime) {
        if (b.length < 4) return false;
        return switch (mime) {
            case "image/png" -> (b[0] & 0xFF) == 0x89 && b[1] == 0x50 && b[2] == 0x4E && b[3] == 0x47;
            case "image/jpeg", "image/jpg" -> (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF;
            case "image/gif" -> b[0] == 'G' && b[1] == 'I' && b[2] == 'F' && b[3] == '8';
            case "image/webp" -> b.length >= 12 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                    && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P';
            default -> false;
        };
    }

    private Resource loadFromSubdir(String subDir, String fileName) {
        String safeFile = sanitizeFileName(fileName);
        Path target = rootDir.resolve(subDir).resolve(safeFile).normalize();
        if (!target.startsWith(rootDir) || !Files.exists(target) || !Files.isRegularFile(target)) {
            throw new IllegalArgumentException("Không tìm thấy tệp hình ảnh.");
        }
        try {
            return new UrlResource(target.toUri());
        } catch (MalformedURLException e) {
            throw new IllegalStateException("Đường dẫn tệp không hợp lệ.", e);
        }
    }

    private String sanitizeSegment(String segment) {
        if (segment == null || segment.isBlank()) {
            throw new IllegalArgumentException("Mã phòng không hợp lệ.");
        }
        return segment.replaceAll("[^a-zA-Z0-9_-]", "");
    }

    private String sanitizeFileName(String name) {
        if (name == null || name.isBlank() || name.contains("..") || name.contains("/") || name.contains("\\")) {
            throw new IllegalArgumentException("Tên tệp không hợp lệ.");
        }
        return name;
    }
}
