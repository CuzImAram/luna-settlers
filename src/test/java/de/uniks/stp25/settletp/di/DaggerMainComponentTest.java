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

        // Ein Beispiel-Provider
        assertNotNull(component.routing(), "routing() sollte nicht null liefern");

        // Jetzt alle no-arg-Methoden im Interface MainComponent testen
        for (Method method : MainComponent.class.getMethods()) {
            // nur diejenigen, die im Interface selbst deklariert sind,
            // keine void-Methoden und keine Methoden aus Object
            if (method.getDeclaringClass().equals(MainComponent.class)
                && method.getParameterCount() == 0
                && !method.getReturnType().equals(void.class)) {

                try {
                    Object result = method.invoke(component);
                    assertNotNull(result,
                        "Provider-Methode " + method.getName() + " lieferte null");
                } catch (Exception e) {
                    fail("Aufruf von " + method.getName() + " schlug fehl: " + e.getMessage());
                }
            }
        }
    }
}