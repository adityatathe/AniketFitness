package com.aniket.aniketfitness.Service;

import com.aniket.aniketfitness.model.PushSubscription;
import com.aniket.aniketfitness.repository.PushSubscriptionRepository;
import jakarta.annotation.PostConstruct;
import java.nio.charset.StandardCharsets;
import java.security.Security;
import java.util.List;
import java.util.UUID;
import nl.martijndwars.webpush.Notification;
import nl.martijndwars.webpush.PushService;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Sends VAPID Web Push notifications to subscribed client/trainer devices. */
@Service
public class WebPushService {

    private static final Logger log = LoggerFactory.getLogger(WebPushService.class);

    private final PushSubscriptionRepository subscriptions;
    private final String publicKey;
    private final String privateKey;
    private final String subject;
    private PushService pushService;

    public WebPushService(
        PushSubscriptionRepository subscriptions,
        @Value("${app.push.vapid.public-key:}") String publicKey,
        @Value("${app.push.vapid.private-key:}") String privateKey,
        @Value("${app.push.vapid.subject:mailto:craftexsoftware@gmail.com}") String subject
    ) {
        this.subscriptions = subscriptions;
        this.publicKey = publicKey == null ? "" : publicKey.trim();
        this.privateKey = privateKey == null ? "" : privateKey.trim();
        this.subject = subject;
    }

    @PostConstruct
    void init() {
        if (Security.getProvider(BouncyCastleProvider.PROVIDER_NAME) == null) {
            Security.addProvider(new BouncyCastleProvider());
        }
        if (!publicKey.isBlank() && !privateKey.isBlank()) {
            try {
                pushService = new PushService(publicKey, privateKey, subject);
            } catch (Exception ex) {
                log.warn("Could not initialize Web Push service: {}", ex.getMessage());
            }
        }
    }

    public String getPublicKey() {
        return publicKey;
    }

    public boolean isConfigured() {
        return pushService != null && !publicKey.isBlank();
    }

    @Transactional
    public void saveSubscription(UUID userId, String endpoint, String p256dh, String auth) {
        PushSubscription sub = subscriptions.findByUserIdAndEndpoint(userId, endpoint)
            .orElseGet(PushSubscription::new);
        sub.setUserId(userId);
        sub.setEndpoint(endpoint);
        sub.setP256dh(p256dh);
        sub.setAuth(auth);
        subscriptions.save(sub);
    }

    @Transactional
    public void removeSubscription(UUID userId, String endpoint) {
        subscriptions.deleteByUserIdAndEndpoint(userId, endpoint);
    }

    public void sendToUser(UUID userId, String title, String body, String url) {
        if (!isConfigured() || userId == null) return;
        List<PushSubscription> userSubs = subscriptions.findByUserId(userId);
        if (userSubs.isEmpty()) return;

        String payload = buildJsonPayload(title, body, url);
        for (PushSubscription sub : userSubs) {
            try {
                Notification notification = new Notification(
                    sub.getEndpoint(),
                    sub.getP256dh(),
                    sub.getAuth(),
                    payload.getBytes(StandardCharsets.UTF_8)
                );
                pushService.send(notification);
            } catch (Exception ex) {
                log.debug("Failed sending push to {}: {}", sub.getId(), ex.getMessage());
            }
        }
    }

    private static String buildJsonPayload(String title, String body, String url) {
        return "{\"title\":\"" + escapeJson(title) +
            "\",\"body\":\"" + escapeJson(body) +
            "\",\"url\":\"" + escapeJson(url != null ? url : "/client/dashboard") + "\"}";
    }

    private static String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "");
    }
}
