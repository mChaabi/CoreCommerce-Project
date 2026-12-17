package OpenStore.OpenStore.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

@Service
public class ImageStorageService {

    private final Path dir;

    public ImageStorageService(@Value("${app.upload.dir:uploads/products}") String uploadDir) {
        this.dir = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    /** Saves a JPG, PNG or WebP and returns its public URL, or null when no file was sent. */
    public String save(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) return null;
        String ext;
        try (var in = file.getInputStream()) {
            ext = extensionFor(in.readNBytes(12));
        }
        if (ext == null) throw new IllegalArgumentException("The photo must be a JPG, PNG or WebP image");

        Files.createDirectories(dir);
        String name = UUID.randomUUID() + "." + ext;
        try (var in = file.getInputStream()) {
            Files.copy(in, dir.resolve(name));
        }
        return "/uploads/products/" + name;     // served by your WebConfig
    }

    private static String extensionFor(byte[] b) {
        if (b.length < 12) return null;
        if ((b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) return "jpg";
        if ((b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G') return "png";
        if (b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P') return "webp";
        return null;
    }
}
