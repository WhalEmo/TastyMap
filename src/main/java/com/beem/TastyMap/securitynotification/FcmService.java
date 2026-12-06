package com.beem.TastyMap.securitynotification;

import com.google.firebase.messaging.ApnsConfig;
import com.google.firebase.messaging.Aps;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.FirebaseMessagingException;
import com.google.firebase.messaging.Message;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
public class FcmService {

    public void sendNotification(
            String fcmToken,
            String title,
            String body,
            Map<String, String> data
    ) throws FirebaseMessagingException {

        Map<String, String> dataPayload = new HashMap<>();
        if (data != null && !data.isEmpty()) {
            dataPayload.putAll(data);
        }
        dataPayload.put("title", title);
        dataPayload.put("body", body);

        ApnsConfig apnsConfig = ApnsConfig.builder()
                .setAps(Aps.builder()
                        .setContentAvailable(true)
                        .build())
                .build();

        Message message = Message.builder()
                .setToken(fcmToken)
                .putAllData(dataPayload)
                .setApnsConfig(apnsConfig)
                .build();

        FirebaseMessaging.getInstance().send(message);
    }
}