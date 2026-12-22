package com.helmy.ecommerce.catalog;

import com.helmy.ecommerce.common.PageResponse;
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

    public ProductService(ProductRepository products, CategoryRepository categories, ImageService images) {
        this.products = products;
        this.categories = categories;
        this.images = images;
    }

    @Transactional
    public ProductResponse create(ProductRequest request) {
        Product product = new Product();
        apply(product, request);
        return ProductResponse.from(products.save(product));
    }

    @Transactional
    public ProductResponse addImage(Long productId, MultipartFile file) {
        Product product = getProductById(productId);
        if (product.getImages() == null) {
            product.setImages(new ArrayList<>());
        }
        Image image = images.upload(file);
        image.setProduct(product);
        product.getImages().add(image);
        return ProductResponse.from(products.save(product));
    }

    @Transactional
    public void updateStock(Product product, int quantity, boolean add) {
        product.setStock(product.getStock() + (add ? quantity : -quantity));
        products.save(product);
    }

    @Transactional
    public void deleteImage(Long productId, Long imageId) {
        Product product = getProductById(productId);
        Image image = product.getImages().stream().filter(candidate -> candidate.getId().equals(imageId))
                .findFirst().orElseThrow(() -> new ResourceNotFoundException("Image not found"));
        images.delete(image);
        product.getImages().remove(image);
    }

    @Transactional
    public ProductResponse update(Long id, ProductRequest request) {
        Product product = getProductById(id);
        apply(product, request);
        return ProductResponse.from(product);
    }

    @Transactional
    public void delete(Long id) {
        Product product = getProductById(id);
        for (Image image : new ArrayList<>(product.getImages())) {
            images.delete(image);
        }
        products.delete(product);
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
        product.setPrice(request.price().doubleValue());
        product.setStock(request.stock());
        product.setIsAvailable(request.isAvailable());
        product.setCategory(category);
    }
}
