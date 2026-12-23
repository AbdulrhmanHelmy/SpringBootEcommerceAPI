package com.helmy.ecommerce.catalog;

import com.helmy.ecommerce.common.ApiResponse;
import com.helmy.ecommerce.common.PageResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping({"/v1/categories", "/categories"})
public class CategoryController {
    private final CategoryService categories;

    public CategoryController(CategoryService categories) {
        this.categories = categories;
    }

    @PostMapping("/admin")
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<ApiResponse<CategoryResponse>> create(@Valid @RequestBody CategoryRequest request) {
        CategoryResponse category = categories.create(request);
        return ResponseEntity.created(ServletUriComponentsBuilder.fromCurrentContextPath().path("/v1/categories/{id}").buildAndExpand(category.id()).toUri())
                .body(new ApiResponse<>("Category created", category));
    }

    @PutMapping("/admin/{id}")
    public ApiResponse<CategoryResponse> update(@PathVariable @Positive Long id, @Valid @RequestBody CategoryRequest request) {
        return new ApiResponse<>("Category updated", categories.update(id, request));
    }

    @DeleteMapping("/admin/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public ResponseEntity<Void> delete(@PathVariable @Positive Long id) {
        categories.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    public ApiResponse<PageResponse<CategoryResponse>> list(
            @RequestParam(defaultValue = "0") @Min(0) @Max(10000) int page,
            @RequestParam(defaultValue = "15") @Min(1) @Max(100) int size) {
        return new ApiResponse<>("Categories retrieved", categories.findAll(page, size));
    }

    @GetMapping("/{id}")
    public ApiResponse<CategoryResponse> get(@PathVariable @Positive Long id) {
        return new ApiResponse<>("Category retrieved", categories.findById(id));
    }

    @GetMapping("/search")
    public ApiResponse<CategoryResponse> findByName(@RequestParam @NotBlank @Size(max = 255) String name) {
        return new ApiResponse<>("Category retrieved", categories.findByName(name));
    }

    @GetMapping("/{id}/products")
    public ApiResponse<CategoryProductsResponse> products(@PathVariable @Positive Long id,
            @RequestParam(defaultValue = "0") @Min(0) @Max(10000) int page,
            @RequestParam(defaultValue = "15") @Min(1) @Max(100) int size) {
        return new ApiResponse<>("Category products retrieved", categories.findProducts(id, page, size));
    }
}
