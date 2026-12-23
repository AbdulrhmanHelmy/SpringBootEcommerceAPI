package com.helmy.ecommerce.catalog;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;

@Service
public class ImageCleanupService {
    private final ImageCleanupRepository operations;
    private final Cloudinary cloudinary;
    private final TransactionTemplate transaction;

    public ImageCleanupService(ImageCleanupRepository operations, Cloudinary cloudinary, PlatformTransactionManager manager) {
        this.operations = operations;
        this.cloudinary = cloudinary;
        transaction = new TransactionTemplate(manager);
        transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    public void deleteAfterCommit(String publicId) {
        Long id = enqueue(publicId);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                process(id);
            }
        });
    }

    public void compensateAfterRollback(String publicId) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_ROLLED_BACK) {
                    Long id = transaction.execute(ignored -> enqueue(publicId));
                    process(id);
                }
            }
        });
    }

    public long retry() {
        for (Long id : operations.pending(PageRequest.of(0, 100))) {
            process(id);
        }
        return operations.count();
    }

    private Long enqueue(String publicId) {
        ImageCleanup cleanup = new ImageCleanup();
        cleanup.setPublicId(publicId);
        return operations.saveAndFlush(cleanup).getId();
    }

    private void process(Long id) {
        transaction.executeWithoutResult(status -> operations.lock(id).ifPresent(cleanup -> {
            try {
                var result = cloudinary.uploader().destroy(cleanup.getPublicId(), ObjectUtils.emptyMap());
                if (result != null && ("ok".equals(result.get("result")) || "not found".equals(result.get("result")))) {
                    operations.delete(cleanup);
                    return;
                }
            } catch (IOException | RuntimeException exception) {
                cleanup.setAttempts(cleanup.getAttempts() + 1);
                return;
            }
            cleanup.setAttempts(cleanup.getAttempts() + 1);
        }));
    }
}
