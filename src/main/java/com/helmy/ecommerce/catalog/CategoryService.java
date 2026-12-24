package com.helmy.ecommerce.catalog;

import com.helmy.ecommerce.audit.AuditService;
import com.helmy.ecommerce.common.PageResponse;
import com.helmy.ecommerce.common.ConflictException;
import com.helmy.ecommerce.common.ResourceNotFoundException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CategoryService {
    private final CategoryRepository categories;
    private final ProductRepository products;
    private final AuditService audit;

    public CategoryService(CategoryRepository categories, ProductRepository products, AuditService audit) {
        this.categories = categories;
        this.products = products;
        this.audit = audit;
    }

    @Transactional
    public CategoryResponse create(CategoryRequest request) {
        Category category = new Category();
        category.setName(request.name());
        category.setDescription(request.description());
        categories.save(category);
        audit.record("CATEGORY_CREATED", "CATEGORY", category.getId());
        return CategoryResponse.from(category);
    }

    @Transactional
    public CategoryResponse update(Long id, CategoryRequest request) {
        Category category = findEntity(id);
        category.setName(request.name());
        category.setDescription(request.description());
        audit.record("CATEGORY_UPDATED", "CATEGORY", id);
        return CategoryResponse.from(category);
    }

    @Transactional
    public void delete(Long id) {
        Category category = findEntity(id);
        if (products.existsByCategory_Id(id)) {
            throw new ConflictException("Category contains products");
        }
        categories.delete(category);
        audit.record("CATEGORY_DELETED", "CATEGORY", id);
    }

    @Transactional(readOnly = true)
    public PageResponse<CategoryResponse> findAll(int page, int size) {
        return PageResponse.from(categories.findAll(PageRequest.of(page, size, Sort.by("id")))
                .map(CategoryResponse::from));
    }

    @Transactional(readOnly = true)
    public CategoryResponse findById(Long id) {
        return CategoryResponse.from(findEntity(id));
    }

    @Transactional(readOnly = true)
    public CategoryResponse findByName(String name) {
        Category category = categories.findByNameIgnoreCase(name);
        if (category == null) {
            throw new ResourceNotFoundException("Category not found");
        }
        return CategoryResponse.from(category);
    }

    @Transactional(readOnly = true)
    public CategoryProductsResponse findProducts(Long id, int page, int size) {
        Category category = findEntity(id);
        var productPage = products.findByCategory_Id(id, PageRequest.of(page, size, Sort.by("id")))
                .map(ProductResponse::from);
        return new CategoryProductsResponse(CategoryResponse.from(category), PageResponse.from(productPage));
    }

    private Category findEntity(Long id) {
        return categories.findById(id).orElseThrow(() -> new ResourceNotFoundException("Category not found"));
    }
}
