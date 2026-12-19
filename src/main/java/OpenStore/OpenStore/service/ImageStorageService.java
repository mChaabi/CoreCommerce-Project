package OpenStore.OpenStore.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

@Service
public class ImageStorageService {

    private static final int MAX_SIDE = 1000;
    private static final long MAX_PIXELS = 40_000_000L;
    private final Path dir;

    public ImageStorageService(@Value("${app.upload.dir:uploads/products}") String uploadDir) {
        this.dir = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    public String save(MultipartFile file) throws IOException { return save(file, 1000); }

    public String save(MultipartFile file, int maxSide) throws IOException {
        if (file == null || file.isEmpty()) return null;
        String type;
        try (var in = file.getInputStream()) { type = typeOf(in.readNBytes(12)); }
        if (type == null) throw new IllegalArgumentException("The photo must be a JPG, PNG or WebP image");

        Files.createDirectories(dir);
        boolean webp = type.equals("webp");
        String name = UUID.randomUUID() + (webp ? ".webp" : ".jpg");
        if (webp) {
            try (var in = file.getInputStream()) { Files.copy(in, dir.resolve(name)); }
        } else {
            writeJpeg(shrink(read(file), maxSide), dir.resolve(name));
        }
        return "/uploads/products/" + name;
    }

    // Checks the size before decoding, so a huge image can't use up the memory
    private static BufferedImage read(MultipartFile file) throws IOException {
        try (var in = ImageIO.createImageInputStream(file.getInputStream())) {
            var readers = ImageIO.getImageReaders(in);
            if (!readers.hasNext()) throw new IllegalArgumentException("This image cannot be read");
            ImageReader reader = readers.next();
            try {
                reader.setInput(in);
                if ((long) reader.getWidth(0) * reader.getHeight(0) > MAX_PIXELS)
                    throw new IllegalArgumentException("The photo is too large (40 megapixels at most)");
                return reader.read(0);
            } finally {
                reader.dispose();
            }
        }
    }

    private static BufferedImage shrink(BufferedImage src, int maxSide) {
        double k = Math.min(1.0, (double) MAX_SIDE / Math.max(src.getWidth(), src.getHeight()));
        int w = Math.max(1, (int) Math.round(src.getWidth() * k)), h = Math.max(1, (int) Math.round(src.getHeight() * k));
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);   // JPEG has no transparency
        Graphics2D g = out.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, w, h);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(src, 0, 0, w, h, null);
        g.dispose();
        return out;
    }

    private static void writeJpeg(BufferedImage image, Path target) throws IOException {
        ImageWriter writer = ImageIO.getImageWritersByFormatName("jpg").next();
        ImageWriteParam param = writer.getDefaultWriteParam();
        param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
        param.setCompressionQuality(0.82f);
        try (var out = ImageIO.createImageOutputStream(target.toFile())) {
            writer.setOutput(out);
            writer.write(null, new IIOImage(image, null, null), param);
        } finally {
            writer.dispose();
        }
    }

    private static String typeOf(byte[] b) {
        if (b.length < 12) return null;
        if ((b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) return "jpg";
        if ((b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G') return "png";
        if (b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P') return "webp";
        return null;
    }
}
