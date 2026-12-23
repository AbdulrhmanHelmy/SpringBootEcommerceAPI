package com.helmy.ecommerce.catalog;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.helmy.ecommerce.common.ExternalServiceException;
import com.helmy.ecommerce.common.UploadTooLargeException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.io.IOException;
import java.net.URI;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;

@Service
public class ImageService {
    private static final long MAX_BYTES = 5L * 1024 * 1024;
    private static final int MAX_DIMENSION = 4096;
    private final Cloudinary cloudinary;
    private final ImageRepository images;

    public ImageService(Cloudinary cloudinary, ImageRepository images) {
        this.cloudinary = cloudinary;
        this.images = images;
    }

    @Transactional
    public Image upload(Product product, MultipartFile file) {
        byte[] content = validatedContent(file);
        Map<?, ?> result = uploadToProvider(content);
        Object url = result == null ? null : result.get("secure_url");
        Object publicId = result == null ? null : result.get("public_id");
        if (!(url instanceof String secureUrl) || !(publicId instanceof String id)
                || id.isBlank() || !isSecureUrl(secureUrl)) {
            throw new ExternalServiceException(null);
        }
        Image image = new Image();
        image.setUrl(secureUrl);
        image.setPubID(id);
        image.setProduct(product);
        return images.save(image);
    }

    @Transactional
    public void delete(Image image) {
        Map<?, ?> result;
        try {
            result = cloudinary.uploader().destroy(image.getPubID(), ObjectUtils.emptyMap());
        } catch (IOException | RuntimeException exception) {
            throw new ExternalServiceException(exception);
        }
        if (result == null || (!"ok".equals(result.get("result")) && !"not found".equals(result.get("result")))) {
            throw new ExternalServiceException(null);
        }
        images.delete(image);
    }

    private Map<?, ?> uploadToProvider(byte[] content) {
        try {
            return cloudinary.uploader().upload(content, Map.of("resource_type", "image"));
        } catch (IOException | RuntimeException exception) {
            throw new ExternalServiceException(exception);
        }
    }

    private byte[] validatedContent(MultipartFile file) {
        if (file.getSize() > MAX_BYTES) {
            throw new UploadTooLargeException();
        }
        if (file.isEmpty()) {
            throw new IllegalArgumentException("Invalid image size");
        }
        try {
            byte[] bytes = file.getBytes();
            if (bytes.length > MAX_BYTES) {
                throw new UploadTooLargeException();
            }
            if (bytes.length == 0) {
                throw new IllegalArgumentException("Invalid image size");
            }
            try (ImageInputStream input = ImageIO.createImageInputStream(new java.io.ByteArrayInputStream(bytes))) {
                if (input == null) {
                    throw new IllegalArgumentException("Invalid image");
                }
                Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
                if (!readers.hasNext()) {
                    throw new IllegalArgumentException("Unsupported image format");
                }
                ImageReader reader = readers.next();
                try {
                    reader.setInput(input, true, true);
                    String format = reader.getFormatName().toLowerCase(Locale.ROOT);
                    if (!("jpeg".equals(format) || "png".equals(format))
                            || reader.getWidth(0) > MAX_DIMENSION || reader.getHeight(0) > MAX_DIMENSION) {
                        throw new IllegalArgumentException("Unsupported image format or dimensions");
                    }
                    reader.read(0);
                    return bytes;
                } finally {
                    reader.dispose();
                }
            }
        } catch (IOException exception) {
            throw new IllegalArgumentException("Invalid image", exception);
        }
    }

    private boolean isSecureUrl(String url) {
        try {
            URI uri = URI.create(url);
            return "https".equalsIgnoreCase(uri.getScheme()) && uri.getHost() != null && uri.getUserInfo() == null;
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }
}
