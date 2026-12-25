package com.example.aesthetics.product;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.ArrayList;
import java.util.UUID;
import javax.imageio.ImageIO;
import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductService {
    private final ProductRepository repository; private final Cloudinary cloudinary; private final Path uploadDir;
    public ProductService(ProductRepository repository, Cloudinary cloudinary,
                          @Value("${app.media.upload-dir:./uploads}") String uploadDir) {
        this.repository = repository; this.cloudinary = cloudinary; this.uploadDir = Path.of(uploadDir).toAbsolutePath().normalize();
    }
    @Transactional(readOnly = true)
    public List<Product> findAll() { return repository.findAll(); }
    @Transactional(readOnly = true)
    public List<Product> search(String query) {
        if (!StringUtils.hasText(query)) return findAll();
        String keyword = query.trim();
        return repository.findByNameContainingIgnoreCase(keyword);
    }
    @Transactional(readOnly = true)
    public Product find(Long id) { return repository.findById(id).orElseThrow(() -> new ProductNotFoundException(String.valueOf(id))); }
    public Product save(Product product) { return repository.save(product); }
    @Transactional
    public void delete(Long id) { Product p = find(id); p.getImages().forEach(this::deleteFromCloudinary); repository.delete(p); }
    @Transactional
    public Product addImages(Long id, List<MultipartFile> files) throws IOException {
        Product p = find(id);
        if (!isCloudinaryConfigured()) {
            throw new IllegalStateException("Cloudinary chưa được cấu hình. Vui lòng cấu hình CLOUDINARY_CLOUD_NAME, CLOUDINARY_API_KEY và CLOUDINARY_API_SECRET.");
        }
        List<String> uploadedPublicIds = new ArrayList<>();
        try {
            for (MultipartFile file : files) {
                validateImage(file);
                String imageId = UUID.randomUUID().toString();
                var result = cloudinary.uploader().upload(file.getBytes(), ObjectUtils.asMap(
                        "public_id", imageId, "folder", "aesthetics/products", "resource_type", "image"));
                String publicId = result.get("public_id").toString();
                uploadedPublicIds.add(publicId);
                p.getImages().add(new ProductImage(imageId, file.getOriginalFilename(), file.getContentType(),
                        result.get("secure_url").toString(), publicId));
            }
            return repository.save(p);
        } catch (Exception exception) {
            uploadedPublicIds.forEach(publicId -> {
                try { cloudinary.uploader().destroy(publicId, ObjectUtils.asMap("resource_type", "image")); }
                catch (Exception ignored) { }
            });
            if (exception instanceof IOException ioException) throw ioException;
            if (exception instanceof RuntimeException runtimeException) throw runtimeException;
            throw new IOException("Không thể upload hình ảnh.", exception);
        }
    }
    @Transactional
    public Product deleteImage(Long id, String imageId) {
        Product p = find(id); p.getImages().removeIf(i -> { if (i.getId().equals(imageId)) { deleteFromCloudinary(i); return true; } return false; }); return repository.save(p);
    }
    private void deleteFromCloudinary(ProductImage image) {
        if (!StringUtils.hasText(image.getPublicId())) return;
        try {
            if (image.getPublicId().startsWith("local:")) Files.deleteIfExists(uploadDir.resolve(image.getPublicId().substring(6)).normalize());
            else cloudinary.uploader().destroy(image.getPublicId(), ObjectUtils.asMap("resource_type", "image"));
        } catch (IOException ignored) { }
    }
    private boolean isCloudinaryConfigured() { return StringUtils.hasText(cloudinary.config.cloudName) && StringUtils.hasText(cloudinary.config.apiKey) && StringUtils.hasText(cloudinary.config.apiSecret); }
    private void validateImage(MultipartFile file) throws IOException {
        if (file.isEmpty() || !StringUtils.hasText(file.getOriginalFilename())) throw new IllegalArgumentException("File hình ảnh không hợp lệ.");
        if (!List.of("image/jpeg", "image/png", "image/webp").contains(file.getContentType())) throw new IllegalArgumentException("Chỉ hỗ trợ ảnh JPEG, PNG hoặc WebP.");
        if (ImageIO.read(file.getInputStream()) == null) throw new IllegalArgumentException("Nội dung file không phải hình ảnh hợp lệ.");
    }
    public static class ProductNotFoundException extends RuntimeException { public ProductNotFoundException(String id) { super("Product not found: " + id); } }
}
