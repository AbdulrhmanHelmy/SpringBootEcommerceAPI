package com.helmy.ecommerce.catalog;

import com.helmy.ecommerce.common.ApiResponse;
import com.helmy.ecommerce.common.PageResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping({"/v1/product", "/product"})
public class ProductController {
    private final ProductService products;
    private final ImageCleanupService cleanup;

    public ProductController(ProductService products, ImageCleanupService cleanup) {
        this.products = products;
        this.cleanup = cleanup;
    }

    @GetMapping
    public ApiResponse<PageResponse<ProductResponse>> list(
            @RequestParam(defaultValue = "0") @Min(0) @Max(10000) int page,
            @RequestParam(defaultValue = "15") @Min(1) @Max(100) int size) {
        return new ApiResponse<>("Products retrieved", products.list(page, size));
    }

    @GetMapping("/search")
    public ApiResponse<PageResponse<ProductResponse>> search(@RequestParam(required = false) @Size(max = 100) String term,
            @RequestParam(required = false) @Positive Long category, @RequestParam(required = false) Boolean available,
            @RequestParam(defaultValue = "id") @Pattern(regexp = "id|price|price-desc|name") String sort,
            @RequestParam(defaultValue = "0") @Min(0) @Max(10000) int page,
            @RequestParam(defaultValue = "15") @Min(1) @Max(100) int size) {
        return new ApiResponse<>("Products retrieved", products.search(term, category, available, sort, page, size));
    }

    @GetMapping("/slug/{slug}")
    public ApiResponse<ProductResponse> slug(@PathVariable @Size(max = 120) String slug) {
        return new ApiResponse<>("Product retrieved", products.bySlug(slug));
    }

    @GetMapping("/admin/inventory/{id}/movements")
    public ApiResponse<PageResponse<InventoryResponse>> movements(@PathVariable @Positive Long id,
            @RequestParam(defaultValue = "0") @Min(0) @Max(10000) int page,
            @RequestParam(defaultValue = "15") @Min(1) @Max(100) int size) {
        return new ApiResponse<>("Inventory movements retrieved", products.movements(id, page, size));
    }

    @GetMapping("/admin/inventory/{id}/reconcile")
    public ApiResponse<InventoryResponse.Reconciliation> reconcile(@PathVariable @Positive Long id) {
        return new ApiResponse<>("Inventory reconciled", products.reconcile(id));
    }

    @PostMapping("/admin/images/cleanup")
    public ApiResponse<Long> retryImageCleanup() {
        return new ApiResponse<>("Pending image cleanup operations", cleanup.retry());
    }

    @GetMapping("/admin/inventory/low-stock")
    public ApiResponse<PageResponse<ProductResponse>> lowStock(@RequestParam(defaultValue = "5") @Min(0) int threshold,
            @RequestParam(defaultValue = "0") @Min(0) @Max(10000) int page,
            @RequestParam(defaultValue = "15") @Min(1) @Max(100) int size) {
        return new ApiResponse<>("Low stock products retrieved", products.lowStock(threshold, page, size));
    }

    @GetMapping("/category")
    public ApiResponse<PageResponse<ProductResponse>> category(
            @RequestParam @NotBlank @Size(max = 255) String categoryName,
            @RequestParam(defaultValue = "0") @Min(0) @Max(10000) int page,
            @RequestParam(defaultValue = "15") @Min(1) @Max(100) int size) {
        return new ApiResponse<>("Products retrieved", products.byCategory(categoryName, page, size));
    }

    @GetMapping("/{id}")
    public ApiResponse<ProductResponse> get(@PathVariable @Positive Long id) {
        return new ApiResponse<>("Product retrieved", products.get(id));
    }

    @PostMapping("/admin")
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<ApiResponse<ProductResponse>> create(@Valid @RequestBody ProductRequest request) {
        ProductResponse product = products.create(request);
        return ResponseEntity.created(ServletUriComponentsBuilder.fromCurrentContextPath().path("/v1/product/{id}").buildAndExpand(product.id()).toUri())
                .body(new ApiResponse<>("Product created", product));
    }

    @PutMapping("/admin/{id}")
    public ApiResponse<ProductResponse> update(@PathVariable @Positive Long id, @Valid @RequestBody ProductRequest request) {
        return new ApiResponse<>("Product updated", products.update(id, request));
    }

    @DeleteMapping("/admin/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public ResponseEntity<Void> delete(@PathVariable @Positive Long id) {
        products.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping(value = "/admin/img/{id}", consumes = "multipart/form-data")
    public ApiResponse<ProductResponse> addImage(@PathVariable @Positive Long id, @RequestParam("image") MultipartFile file) {
        return new ApiResponse<>("Image added", products.addImage(id, file));
    }

    @DeleteMapping("/admin/img/{id}/{imgId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public ResponseEntity<Void> deleteImage(@PathVariable @Positive Long id, @PathVariable @Positive Long imgId) {
        products.deleteImage(id, imgId);
        return ResponseEntity.noContent().build();
    }
}
