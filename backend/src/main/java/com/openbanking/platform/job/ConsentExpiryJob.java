package com.openbanking.platform.job;

import com.openbanking.platform.service.ConsentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ConsentExpiryJob {

    private final ConsentService consentService;

    /**
     * Runs every 15 minutes to mark expired consents.
     * 900,000 milliseconds = 15 minutes.
     */
    @Scheduled(fixedRate = 900000)
    public void markExpiredConsents() {
        log.info("Starting Consent Expiry Job...");
        try {
            consentService.expireConsents();
            log.info("Consent Expiry Job completed successfully.");
        } catch (Exception e) {
            log.error("Error occurred during Consent Expiry Job", e);
        }
    }
}
