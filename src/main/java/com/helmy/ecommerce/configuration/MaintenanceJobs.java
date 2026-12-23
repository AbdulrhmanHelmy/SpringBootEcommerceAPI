package com.helmy.ecommerce.configuration;

import com.helmy.ecommerce.auth.EmailVerificationService;
import com.helmy.ecommerce.auth.SessionService;
import com.helmy.ecommerce.catalog.ImageCleanupService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class MaintenanceJobs {
    private final SessionService sessions;
    private final EmailVerificationService verification;
    private final ImageCleanupService images;

    public MaintenanceJobs(SessionService sessions, EmailVerificationService verification, ImageCleanupService images) {
        this.sessions = sessions;
        this.verification = verification;
        this.images = images;
    }

    @Scheduled(fixedDelayString = "${ecommerce.jobs.credential-cleanup-ms:3600000}", initialDelayString = "${ecommerce.jobs.credential-cleanup-ms:3600000}")
    public void cleanupCredentials() {
        sessions.deleteExpiredSessions();
        verification.deleteExpiredTokens();
    }

    @Scheduled(fixedDelayString = "${ecommerce.jobs.image-cleanup-ms:60000}", initialDelayString = "${ecommerce.jobs.image-cleanup-ms:60000}")
    public void cleanupImages() {
        images.retry();
    }
}
