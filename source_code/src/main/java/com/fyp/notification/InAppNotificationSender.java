package com.fyp.notification;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class InAppNotificationSender implements NotificationSender {
    private final List<String> deliveryLog = new ArrayList<>();

    @Override
    public void sendNotification(String recipientGroupOrUser, String message) {
        deliveryLog.add("[TO: " + recipientGroupOrUser + "] " + message);
    }

    public List<String> getDeliveryLog() {
        return Collections.unmodifiableList(deliveryLog);
    }
}
