package com.helmy.ecommerce.catalog;

import com.helmy.ecommerce.audit.AuditService;
import com.helmy.ecommerce.common.ConflictException;
import com.helmy.ecommerce.common.ResourceNotFoundException;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import java.util.Optional;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class ProductServiceTest {
    private final ProductRepository products = mock(ProductRepository.class);
    private final CategoryRepository categories = mock(CategoryRepository.class);
    private final ImageService images = mock(ImageService.class);
    private final EntityManager entityManager = mock(EntityManager.class);
    private final InventoryMovementRepository movements = mock(InventoryMovementRepository.class);
    private final AuditService audit = mock(AuditService.class);
    private final ProductService service = new ProductService(products, categories, images, entityManager, movements, audit);

    @Test
    void stockMutationRecordsSignedMovementAndRejectsOverflowOrInvalidQuantity() {
        Product product = new Product();
        product.setId(8L);
        product.setStock(5);
        service.updateStock(product, 2, false);
        assertThat(product.getStock()).isEqualTo(3);
        service.updateStock(product, 4, true);
        assertThat(product.getStock()).isEqualTo(7);
        var records = ArgumentCaptor.forClass(InventoryMovement.class);
        verify(movements, times(2)).save(records.capture());
        assertThat(records.getAllValues()).extracting(InventoryMovement::getQuantityDelta).containsExactly(-2, 4);
        assertThat(records.getAllValues()).extracting(InventoryMovement::getStockAfter).containsExactly(3, 7);
        assertThatThrownBy(() -> service.updateStock(product, 8, false)).isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> service.updateStock(product, 0, true)).isInstanceOf(ConflictException.class);
        product.setStock(Integer.MAX_VALUE);
        assertThatThrownBy(() -> service.updateStock(product, 1, true)).isInstanceOf(ConflictException.class);
        assertThat(product.getStock()).isEqualTo(Integer.MAX_VALUE);
        verify(movements, times(2)).save(any());
    }

    @Test
    void historicalReferencesPreventProviderDeletionAndMissingImageIsRejected() {
        Product product = new Product();
        product.setId(3L);
        Image image = new Image();
        image.setId(10L);
        product.setImages(new java.util.ArrayList<>(java.util.List.of(image)));
        when(products.findByIdForUpdate(3L)).thenReturn(Optional.of(product));
        when(products.hasOrderHistory(3L)).thenReturn(true);
        assertThatThrownBy(() -> service.delete(3L)).isInstanceOf(ConflictException.class);
        verifyNoInteractions(images);
        when(products.hasOrderHistory(3L)).thenReturn(false);
        when(products.hasCartReferences(3L)).thenReturn(true);
        assertThatThrownBy(() -> service.delete(3L)).isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> service.deleteImage(3L, 99L)).isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.lockProduct(99L)).isInstanceOf(ResourceNotFoundException.class);
        verifyNoInteractions(images);
        when(products.hasCartReferences(3L)).thenReturn(false);
        service.delete(3L);
        verify(images).delete(image);
        verify(products).delete(product);
    }
}
