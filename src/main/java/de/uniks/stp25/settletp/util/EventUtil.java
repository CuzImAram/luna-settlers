package de.uniks.stp25.settletp.util;

import java.util.HashMap;
import java.util.Map;

public class EventUtil {
    private Map<String, Object> event = new HashMap<>();

    public EventUtil(
            String type,
            Object... keyValues
    ) {
        event.put("type", type);
        for (int i = 0; i < keyValues.length; i += 2) {
            if (i + 1 < keyValues.length) {
                event.put(keyValues[i].toString(), keyValues[i + 1]);
            }
        }

    }

    public Map<String, Object> getEvent() {
        return event;
    }
}
