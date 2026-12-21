package com.aniket.aniketfitness.Service;

import com.aniket.aniketfitness.model.ClientAsset;
import com.aniket.aniketfitness.repository.ClientAssetRepository;
import com.aniket.aniketfitness.util.FileSecurityUtil;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Automatically deletes progress photos older than the configured retention period
 * (default: 6 months) from both disk and database to reduce server storage overhead.
 */
@Service
public class PhotoRetentionService {

    private static final Logger log = LoggerFactory.getLogger(PhotoRetentionService.class);
    private static final Path UPLOAD_ROOT = Paths.get("uploads", "client-assets");

    private final ClientAssetRepository assets;
    private final int retentionMonths;

    public PhotoRetentionService(
        ClientAssetRepository assets,
        @Value("${app.photos.retention-months:6}") int retentionMonths
    ) {
        this.assets = assets;
        this.retentionMonths = Math.max(1, retentionMonths);
    }

    @EventListener(ApplicationReadyEvent.class)
    public void purgeOnStartup() {
        purgeExpiredPhotos();
    }

    @Scheduled(cron = "0 0 3 * * *", zone = "Asia/Kolkata")
    @Transactional
    public int purgeExpiredPhotos() {
        Instant cutoff = ZonedDateTime.now(ZoneOffset.UTC)
            .minusMonths(retentionMonths)
            .toInstant();

        List<ClientAsset> expired = assets.findByAssetTypeAndCreatedAtBefore(
            ClientAsset.AssetType.PROGRESS_PHOTO,
            cutoff
        );
        if (expired.isEmpty()) {
            return 0;
        }

        int deletedCount = 0;
        long freedBytes = 0L;
        for (ClientAsset asset : expired) {
            try {
                if (asset.getObjectKey() != null && !asset.getObjectKey().isBlank()) {
                    Path safePath = FileSecurityUtil.resolveContainedPath(
                        UPLOAD_ROOT,
                        Paths.get(asset.getObjectKey())
                    );
                    Files.deleteIfExists(safePath);
                }
                freedBytes += asset.getByteSize() != null ? asset.getByteSize() : 0L;
                assets.delete(asset);
                deletedCount++;
            } catch (IOException | SecurityException ex) {
                log.warn("Could not delete expired photo {}: {}", asset.getId(), ex.getMessage());
            }
        }

        if (deletedCount > 0) {
            log.info(
                "Purged {} progress photo(s) older than {} month(s), freeing ~{} KB.",
                deletedCount,
                retentionMonths,
                Math.max(1, freedBytes / 1024)
            );
        }
        return deletedCount;
    }
}
