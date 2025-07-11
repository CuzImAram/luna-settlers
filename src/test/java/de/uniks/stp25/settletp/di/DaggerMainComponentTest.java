package de.uniks.stp25.settletp.di;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.fail;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.di.components.DaggerMainComponent;
import de.uniks.stp25.settletp.di.components.MainComponent;
import java.lang.reflect.Method;
import org.junit.jupiter.api.Test;

public class DaggerMainComponentTest {

    @Test
    void componentShouldProvideAllDependencies() {
        // Arrange
        App app = new App();
        MainComponent component = DaggerMainComponent.builder()
            .mainApp(app)
            .build();

        assertNotNull(component.routing(), "routing() should not be null");

        for (Method method : MainComponent.class.getMethods()) {
            if (method.getDeclaringClass().equals(MainComponent.class)
                && method.getParameterCount() == 0
                && !method.getReturnType().equals(void.class)) {

                try {
                    Object result = method.invoke(component);
                    assertNotNull(result,
                        "Provider method " + method.getName() + " returned null");
                } catch (Exception e) {
                    fail("Call of " + method.getName() + " quit with exception: " + e.getMessage());
                }
            }
        }
    }
}