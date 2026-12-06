package com.beem.TastyMap.event.listener;

import com.beem.TastyMap.event.model.FcmNotificationEvent;
import com.beem.TastyMap.security.device.repo.UserDeviceRepo;
import com.beem.TastyMap.security.device.service.UserDeviceService;
import com.beem.TastyMap.securitynotification.FcmService;
import com.google.firebase.messaging.FirebaseMessagingException;
import com.google.firebase.messaging.MessagingErrorCode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSource;
import org.springframework.context.event.EventListener;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;

@Component
public class FcmListener {
    private static final Logger log = LoggerFactory.getLogger(FcmListener.class);

    private final UserDeviceRepo userDeviceRepo;
    private final UserDeviceService userDeviceService;
    private final FcmService fcmService;
    private final MessageSource messageSource;

    public FcmListener(
            UserDeviceRepo userDeviceRepo,
            UserDeviceService userDeviceService,
            FcmService fcmService,
            MessageSource messageSource
    ) {
        this.userDeviceRepo = userDeviceRepo;
        this.userDeviceService = userDeviceService;
        this.fcmService = fcmService;
        this.messageSource = messageSource;
    }

    private String getMessage(String code, Object[] args, Locale locale) {
        return messageSource.getMessage(code, args, locale);
    }

    @EventListener
    public void handleFcm(FcmNotificationEvent event) {
        List<String> fcmTokens = userDeviceRepo.findActiveAndEnabledFcmTokensByUserId(event.getUserId());

        if (fcmTokens.isEmpty()) {
            log.debug("Kullanıcı ID {} için aktif FCM token bulunamadı, bildirim atlandı.", event.getUserId());
            return;
        }

        Locale locale = LocaleContextHolder.getLocale();
        String title = getMessage(event.getTitleCode(), null, locale);
        String body = getMessage(event.getBodyCode(), event.getBodyArgs(), locale);

        for (String token : fcmTokens) {
            try {
                fcmService.sendNotification(token, title, body, event.getPayloadData());
                log.debug("FCM bildirimi gönderildi. userId={}", event.getUserId());
            } catch (Exception e) {
                FirebaseMessagingException fcmEx = extractFcmException(e);
                if (fcmEx != null && isInvalidToken(fcmEx.getMessagingErrorCode())) {
                    userDeviceService.clearFcmToken(token);
                    log.info("Geçersiz FCM token temizlendi. userId={}, errorCode={}",
                            event.getUserId(), fcmEx.getMessagingErrorCode());
                } else {
                    log.error("FCM bildirimi gönderilemedi. userId={}, hata={}",
                            event.getUserId(), e.getMessage(), e);
                }
            }
        }
    }

    private FirebaseMessagingException extractFcmException(Throwable throwable) {
        Throwable current = throwable;
        while (current != null) {
            if (current instanceof FirebaseMessagingException fcmEx) {
                return fcmEx;
            }
            current = current.getCause();
        }
        return null;
    }

    private boolean isInvalidToken(MessagingErrorCode code) {
        return code == MessagingErrorCode.UNREGISTERED
                || code == MessagingErrorCode.INVALID_ARGUMENT;
    }
}