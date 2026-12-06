package com.fyp.notification;

public interface NotificationSender {
    void sendNotification(String recipientGroupOrUser, String message);
}
