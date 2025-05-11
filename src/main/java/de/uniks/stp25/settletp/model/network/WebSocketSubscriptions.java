package de.uniks.stp25.settletp.model.network;

public final class WebSocketSubscriptions {

    public static final String SUBSCRIBE_GROUPS = "{\"event\":\"subscribe\",\"data\":\"groups.*.*\"}";
    public static final String SUBSCRIBE_MESSAGES_TEMPLATE = "{\"event\":\"subscribe\",\"data\":\"messages.%s\"}";
    public static final String SUBSCRIBE_GROUP_TEMPLATE = "{\"event\":\"subscribe\",\"data\":\"groups.%s.%s\"}";

    // Helper methods
    public static String subscribeToMessages(String groupId) {
        return String.format(SUBSCRIBE_MESSAGES_TEMPLATE, groupId);
    }

    public static String subscribeToGroup(String userId, String groupId) {
        return String.format(SUBSCRIBE_GROUP_TEMPLATE, userId, groupId);
    }

}
