package com.aniket.aniketfitness;

import com.aniket.aniketfitness.Service.PhotoRetentionService;
import com.aniket.aniketfitness.model.ClientAsset;
import com.aniket.aniketfitness.model.User;
import com.aniket.aniketfitness.repository.ClientAssetRepository;
import com.aniket.aniketfitness.repository.UserRepository;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class PhotoRetentionServiceTests {

    @Autowired
    private PhotoRetentionService retentionService;

    @Autowired
    private ClientAssetRepository assets;

    @Autowired
    private UserRepository users;

    @Test
    void purgesProgressPhotosOlderThanSixMonthsButKeepsRecentAndReports() throws Exception {
        User user = new User();
        user.setEmail("retention-test@aniketfitness.local");
        user.setFullName("Retention Tester");
        user.setRole(User.Role.CLIENT);
        user.setIsActive(true);
        user = users.saveAndFlush(user);
        UUID clientId = user.getId();
        Path userDir = Paths.get("uploads", "client-assets", clientId.toString());
        Files.createDirectories(userDir);

        Path oldPhotoPath = userDir.resolve("old-photo.jpg");
        Path recentPhotoPath = userDir.resolve("recent-photo.jpg");
        Path oldReportPath = userDir.resolve("old-report.pdf");
        Files.writeString(oldPhotoPath, "old-img");
        Files.writeString(recentPhotoPath, "new-img");
        Files.writeString(oldReportPath, "old-pdf");

        Instant sevenMonthsAgo = ZonedDateTime.now(ZoneOffset.UTC).minusMonths(7).toInstant();

        ClientAsset oldPhoto = new ClientAsset();
        oldPhoto.setClientId(clientId);
        oldPhoto.setAssetType(ClientAsset.AssetType.PROGRESS_PHOTO);
        oldPhoto.setObjectKey(oldPhotoPath.toString());
        oldPhoto.setOriginalName("old-photo.jpg");
        oldPhoto.setMimeType("image/jpeg");
        oldPhoto.setByteSize(7L);
        oldPhoto.setCreatedAt(sevenMonthsAgo);
        oldPhoto = assets.saveAndFlush(oldPhoto);

        ClientAsset recentPhoto = new ClientAsset();
        recentPhoto.setClientId(clientId);
        recentPhoto.setAssetType(ClientAsset.AssetType.PROGRESS_PHOTO);
        recentPhoto.setObjectKey(recentPhotoPath.toString());
        recentPhoto.setOriginalName("recent-photo.jpg");
        recentPhoto.setMimeType("image/jpeg");
        recentPhoto.setByteSize(7L);
        recentPhoto.setCreatedAt(Instant.now());
        recentPhoto = assets.saveAndFlush(recentPhoto);

        ClientAsset oldReport = new ClientAsset();
        oldReport.setClientId(clientId);
        oldReport.setAssetType(ClientAsset.AssetType.HEALTH_REPORT);
        oldReport.setObjectKey(oldReportPath.toString());
        oldReport.setOriginalName("old-report.pdf");
        oldReport.setMimeType("application/pdf");
        oldReport.setByteSize(7L);
        oldReport.setCreatedAt(sevenMonthsAgo);
        oldReport = assets.saveAndFlush(oldReport);

        try {
            int purged = retentionService.purgeExpiredPhotos();
            assertEquals(1, purged);
            assertFalse(assets.findById(oldPhoto.getId()).isPresent());
            assertFalse(Files.exists(oldPhotoPath));
            assertTrue(assets.findById(recentPhoto.getId()).isPresent());
            assertTrue(Files.exists(recentPhotoPath));
            assertTrue(assets.findById(oldReport.getId()).isPresent());
            assertTrue(Files.exists(oldReportPath));
        } finally {
            Files.deleteIfExists(oldPhotoPath);
            Files.deleteIfExists(recentPhotoPath);
            Files.deleteIfExists(oldReportPath);
            Files.deleteIfExists(userDir);
        }
    }
}
