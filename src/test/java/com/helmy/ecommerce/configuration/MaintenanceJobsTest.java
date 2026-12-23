package com.helmy.ecommerce.configuration;

import com.helmy.ecommerce.auth.EmailVerificationService;
import com.helmy.ecommerce.auth.SessionService;
import com.helmy.ecommerce.catalog.ImageCleanupService;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.*;

class MaintenanceJobsTest {
    @Test
    void scheduledOperationsDelegateToTheExistingCleanupServices() {
        SessionService sessions = mock(SessionService.class);
        EmailVerificationService verification = mock(EmailVerificationService.class);
        ImageCleanupService images = mock(ImageCleanupService.class);
        MaintenanceJobs jobs = new MaintenanceJobs(sessions, verification, images);
        jobs.cleanupCredentials();
        jobs.cleanupImages();
        verify(sessions).deleteExpiredSessions();
        verify(verification).deleteExpiredTokens();
        verify(images).retry();
    }
}
