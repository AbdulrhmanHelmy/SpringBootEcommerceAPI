package com.helmy.ecommerce.catalog;

import com.helmy.ecommerce.audit.AuditService;
import com.helmy.ecommerce.common.ConflictException;
import com.helmy.ecommerce.common.Money;
import com.helmy.ecommerce.common.PageResponse;
import com.helmy.ecommerce.common.ResourceNotFoundException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.Locale;
import java.util.UUID;

@Service
public class ProductService {
    private final ProductRepository products;
    private final CategoryRepository categories;
    private final ImageService images;
    private final EntityManager entityManager;
    private final InventoryMovementRepository movements;
    private final AuditService audit;

    public ProductService(ProductRepository products, CategoryRepository categories, ImageService images, EntityManager entityManager, InventoryMovementRepository movements, AuditService audit) {
        this.products = products;
        this.categories = categories;
        this.images = images;
        this.entityManager = entityManager;
        this.movements = movements;
        this.audit = audit;
    }

    @Transactional
    public ProductResponse create(ProductRequest request) {
        Product product = new Product();
        apply(product, request);
        products.saveAndFlush(product);
        recordMovement(product, product.getStock(), "INITIAL");
        audit.record("PRODUCT_CREATED", "PRODUCT", product.getId());
        return ProductResponse.from(product);
    }

    @Transactional
    public ProductResponse addImage(Long productId, MultipartFile file) {
        Product product = lockProduct(productId);
        if (product.getImages() == null) {
            product.setImages(new ArrayList<>());
        }
        Image image = images.upload(product, file);
        product.getImages().add(image);
        audit.record("PRODUCT_IMAGE_ADDED", "PRODUCT", productId);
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
        recordMovement(product, add ? quantity : -quantity, add ? "RESTORE" : "CHECKOUT");
    }

    @Transactional
    public void deleteImage(Long productId, Long imageId) {
        Product product = lockProduct(productId);
        Image image = product.getImages().stream().filter(candidate -> candidate.getId().equals(imageId))
                .findFirst().orElseThrow(() -> new ResourceNotFoundException("Image not found"));
        images.delete(image);
        product.getImages().remove(image);
        audit.record("PRODUCT_IMAGE_REMOVED", "PRODUCT", productId);
    }

    @Transactional
    public ProductResponse update(Long id, ProductRequest request) {
        Product product = lockProduct(id);
        int previous = product.getStock();
        apply(product, request);
        if (previous != product.getStock()) {
            recordMovement(product, product.getStock() - previous, "ADJUSTMENT");
        }
        audit.record("PRODUCT_UPDATED", "PRODUCT", id);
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
        audit.record("PRODUCT_DELETED", "PRODUCT", id);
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

    private void recordMovement(Product product, int delta, String reason) {
        InventoryMovement movement = new InventoryMovement();
        movement.setProductId(product.getId());
        movement.setQuantityDelta(delta);
        movement.setStockAfter(product.getStock());
        movement.setReason(reason);
        movements.save(movement);
    }

    @Transactional(readOnly = true)
    public PageResponse<InventoryResponse> movements(Long id, int page, int size) {
        return PageResponse.from(movements.findByProductId(id, PageRequest.of(page, size, Sort.by("id"))).map(InventoryResponse::from));
    }

    @Transactional(readOnly = true)
    public InventoryResponse.Reconciliation reconcile(Long id) {
        Product product = getProductById(id);
        long recorded = movements.total(id);
        return new InventoryResponse.Reconciliation(id, product.getStock(), recorded, recorded == product.getStock());
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> lowStock(int threshold, int page, int size) {
        return PageResponse.from(products.findByStockLessThanEqual(threshold, PageRequest.of(page, size, Sort.by("stock", "id"))).map(ProductResponse::from));
    }

    @Transactional(readOnly = true)
    public ProductResponse bySlug(String slug) {
        return ProductResponse.from(products.findBySlug(slug).orElseThrow(() -> new ResourceNotFoundException("Product not found")));
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> search(String term, Long category, Boolean available, String sort, int page, int size) {
        Sort ordering = switch (sort) {
            case "price" -> Sort.by("price", "id");
            case "price-desc" -> Sort.by(Sort.Direction.DESC, "price").and(Sort.by("id"));
            case "name" -> Sort.by("name", "id");
            default -> Sort.by("id");
        };
        return PageResponse.from(products.search(term, category, available, PageRequest.of(page, size, ordering)).map(ProductResponse::from));
    }

    private void apply(Product product, ProductRequest request) {
        Category category = categories.findByNameIgnoreCase(request.categoryDto().name());
        if (category == null) {
            throw new ResourceNotFoundException("Category not found");
        }
        product.setName(request.name());
        if (request.sku() != null || product.getSku() == null) {
            product.setSku(request.sku() == null ? "SKU-" + UUID.randomUUID() : request.sku().toUpperCase(Locale.ROOT));
        }
        if (request.slug() != null || product.getSlug() == null) {
            product.setSlug(request.slug() == null ? "product-" + UUID.randomUUID() : request.slug());
        }
        product.setDescription(request.description());
        product.setCurrency(request.currency());
        product.setPrice(Money.amount(request.price()));
        product.setStock(request.stock());
        product.setIsAvailable(request.isAvailable());
        product.setCategory(category);
    }
}
