package com.helmy.ecommerce.catalog;

import com.helmy.ecommerce.common.PageResponse;
import com.helmy.ecommerce.common.ConflictException;
import com.helmy.ecommerce.common.Money;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.transaction.annotation.Propagation;
import com.helmy.ecommerce.common.ResourceNotFoundException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.util.ArrayList;

@Service
public class ProductService {
    private final ProductRepository products;
    private final CategoryRepository categories;
    private final ImageService images;
    private final EntityManager entityManager;

    public ProductService(ProductRepository products, CategoryRepository categories, ImageService images, EntityManager entityManager) {
        this.products = products;
        this.categories = categories;
        this.images = images;
        this.entityManager = entityManager;
    }

    @Transactional
    public ProductResponse create(ProductRequest request) {
        Product product = new Product();
        apply(product, request);
        return ProductResponse.from(products.save(product));
    }

    @Transactional
    public ProductResponse addImage(Long productId, MultipartFile file) {
        Product product = lockProduct(productId);
        if (product.getImages() == null) {
            product.setImages(new ArrayList<>());
        }
        Image image = images.upload(product, file);
        product.getImages().add(image);
        return ProductResponse.from(products.save(product));
    }

    @Transactional
    public void updateStock(Product product, int quantity, boolean add) {
        if (quantity <= 0 || (!add && product.getStock() < quantity)) {
            throw new ConflictException("Insufficient product stock");
        }
        try {
            product.setStock(add ? Math.addExact(product.getStock(), quantity) : product.getStock() - quantity);
        } catch (ArithmeticException exception) {
            throw new ConflictException("Stock limit exceeded");
        }
        products.save(product);
    }

    @Transactional
    public void deleteImage(Long productId, Long imageId) {
        Product product = lockProduct(productId);
        Image image = product.getImages().stream().filter(candidate -> candidate.getId().equals(imageId))
                .findFirst().orElseThrow(() -> new ResourceNotFoundException("Image not found"));
        images.delete(image);
        product.getImages().remove(image);
    }

    @Transactional
    public ProductResponse update(Long id, ProductRequest request) {
        Product product = lockProduct(id);
        apply(product, request);
        return ProductResponse.from(product);
    }

    @Transactional
    public void delete(Long id) {
        Product product = lockProduct(id);
        if (products.hasOrderHistory(id) || products.hasCartReferences(id) || products.hasWishlistReferences(id)) {
            throw new ConflictException("Product is referenced by existing records");
        }
        for (Image image : new ArrayList<>(product.getImages())) {
            images.delete(image);
        }
        products.delete(product);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public Product lockProduct(Long id) {
        Product product = products.findByIdForUpdate(id).orElseThrow(() -> new ResourceNotFoundException("Product not found"));
        entityManager.refresh(product, LockModeType.PESSIMISTIC_WRITE);
        return product;
    }

    public Product getProductById(Long id) {
        return products.findById(id).orElseThrow(() -> new ResourceNotFoundException("Product not found"));
    }

    @Transactional(readOnly = true)
    public ProductResponse get(Long id) {
        return ProductResponse.from(getProductById(id));
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> byCategory(String categoryName, int page, int size) {
        return PageResponse.from(products.findByCategory_Name(categoryName, PageRequest.of(page, size, Sort.by("id")))
                .map(ProductResponse::from));
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> list(int page, int size) {
        return PageResponse.from(products.findAll(PageRequest.of(page, size, Sort.by("id")))
                .map(ProductResponse::from));
    }

    private void apply(Product product, ProductRequest request) {
        Category category = categories.findByNameIgnoreCase(request.categoryDto().name());
        if (category == null) {
            throw new ResourceNotFoundException("Category not found");
        }
        product.setName(request.name());
        product.setDescription(request.description());
        product.setCurrency(request.currency());
        product.setPrice(Money.amount(request.price()));
        product.setStock(request.stock());
        product.setIsAvailable(request.isAvailable());
        product.setCategory(category);
    }
}
