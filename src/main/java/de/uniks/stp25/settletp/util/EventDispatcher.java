package de.uniks.stp25.settletp.util;

import de.uniks.stp25.settletp.services.annotation.OnEvent;

import javax.inject.Inject;
import javax.inject.Singleton;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Singleton
public class EventDispatcher {

    @Inject
    public EventDispatcher() {
        // Default constructor for dependency injection
    }
    private final Map<String, List<MethodInvoker>> handlers = new HashMap<>();

    public void register(Object listener) {
        for (Method method : listener.getClass().getDeclaredMethods()) {
            OnEvent annotation = method.getAnnotation(OnEvent.class);
            if (annotation != null) {
                String eventType = annotation.value();
                method.setAccessible(true);
                handlers
                    .computeIfAbsent(eventType, k -> new ArrayList<>())
                    .add(new MethodInvoker(listener, method));
            }
        }
    }

    public void unregister(Object listener) {
        for (List<MethodInvoker> invokers : handlers.values()) {
            invokers.removeIf(invoker -> invoker.target.equals(listener));
        }
    }

    public void emit(Map<String, Object> event) {
        Object typeObj = event.get("type");
        if (!(typeObj instanceof String type)) {
            return;
        }

        List<MethodInvoker> invokers = handlers.get(type);
        if (invokers != null) {
            for (MethodInvoker invoker : invokers) {
                try {
                    invoker.invoke(event);
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }
    }

    private static class MethodInvoker {

        private final Object target;
        private final Method method;

        public MethodInvoker(Object target, Method method) {
            this.target = target;
            this.method = method;
        }

        public void invoke(Map<String, Object> data) throws Exception {
            if (method.getParameterCount() == 1 &&
                method.getParameterTypes()[0].isAssignableFrom(Map.class)) {
                method.invoke(target, data);
            } else {
                method.invoke(target);
            }
        }
    }
}