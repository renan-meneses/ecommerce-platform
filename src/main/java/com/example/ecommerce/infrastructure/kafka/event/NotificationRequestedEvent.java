package com.example.ecommerce.infrastructure.kafka.event;

public class NotificationRequestedEvent extends BaseEvent {

    private NotificationPayload payload;

    public NotificationRequestedEvent() {
        super();
        setEventType("NOTIFICATION_REQUESTED");
        setVersion(1);
    }

    public NotificationRequestedEvent(String correlationId, NotificationPayload payload) {
        super("NOTIFICATION_REQUESTED", correlationId, 1);
        this.payload = payload;
    }

    public NotificationPayload getPayload() { return payload; }
    public void setPayload(NotificationPayload payload) { this.payload = payload; }

    public static class NotificationPayload {
        private Long userId;
        private String type;
        private String title;
        private String message;
        private String channel;

        public Long getUserId() { return userId; }
        public void setUserId(Long userId) { this.userId = userId; }
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
        public String getChannel() { return channel; }
        public void setChannel(String channel) { this.channel = channel; }
    }
}
