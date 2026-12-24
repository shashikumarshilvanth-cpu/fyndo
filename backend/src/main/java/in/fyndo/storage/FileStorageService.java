package in.fyndo.storage;

import in.fyndo.api.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.UUID;

@Service
public class FileStorageService {
    private static final long MAX_BYTES = 8L * 1024 * 1024;
    private final Path root;

    public FileStorageService(@Value("${fyndo.storage.location}") String storageLocation) {
        this.root = Path.of(storageLocation).toAbsolutePath().normalize();
        try { Files.createDirectories(root); }
        catch (IOException exception) { throw new IllegalStateException("Could not create the image storage directory.", exception); }
    }

    public UploadResponse store(MultipartFile file) {
        if (file == null || file.isEmpty()) throw ApiException.badRequest("Choose an image to upload.");
        if (file.getSize() > MAX_BYTES) throw ApiException.badRequest("Images must be 8 MB or smaller.");
        byte[] bytes;
        try { bytes = file.getBytes(); }
        catch (IOException exception) { throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "The image could not be read."); }

        String extension = imageExtension(bytes);
        if (extension == null) throw ApiException.badRequest("Upload a valid JPG, PNG, or WEBP image.");
        String fileName = UUID.randomUUID() + extension;
        Path destination = root.resolve(fileName).normalize();
        if (!destination.startsWith(root)) throw ApiException.badRequest("Invalid file name.");
        try { Files.write(destination, bytes); }
        catch (IOException exception) { throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "The image could not be stored."); }
        return new UploadResponse("/api/v1/media/" + fileName, fileName, bytes.length);
    }

    public StoredMedia read(String fileName) {
        if (fileName == null || !fileName.matches("[a-zA-Z0-9._-]{1,180}")) throw ApiException.notFound("Image not found.");
        Path path = root.resolve(fileName).normalize();
        if (!path.startsWith(root) || !Files.isRegularFile(path)) throw ApiException.notFound("Image not found.");
        try {
            String type = switch (fileName.toLowerCase(Locale.ROOT).substring(fileName.lastIndexOf('.') + 1)) {
                case "jpg", "jpeg" -> "image/jpeg";
                case "png" -> "image/png";
                case "webp" -> "image/webp";
                default -> "application/octet-stream";
            };
            return new StoredMedia(Files.readAllBytes(path), type);
        } catch (IOException exception) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "The image could not be read.");
        }
    }

    public record StoredMedia(byte[] bytes, String contentType) { }

    private String imageExtension(byte[] bytes) {
        if (bytes.length >= 3 && (bytes[0] & 0xff) == 0xff && (bytes[1] & 0xff) == 0xd8 && (bytes[2] & 0xff) == 0xff) return ".jpg";
        if (bytes.length >= 8 && (bytes[0] & 0xff) == 0x89 && bytes[1] == 'P' && bytes[2] == 'N' && bytes[3] == 'G') return ".png";
        if (bytes.length >= 12 && new String(bytes, 0, 4, java.nio.charset.StandardCharsets.US_ASCII).equals("RIFF")
                && new String(bytes, 8, 4, java.nio.charset.StandardCharsets.US_ASCII).equals("WEBP")) return ".webp";
        return null;
    }
}
