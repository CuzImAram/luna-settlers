package de.uniks.stp25.settletp.di;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.fail;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.di.components.DaggerMainComponent;
import de.uniks.stp25.settletp.di.components.MainComponent;
import org.junit.jupiter.api.Test;

public class DaggerMainComponentTest {

    @Test
    void componentShouldProvideAllDependencies() {
        // Arrange: Erzeuge eine App-Instanz (je nach Konstruktor ggf. ein Mock verwenden)
        App app = new App();

        // Baue die Komponente wie im echten Code
        MainComponent component = DaggerMainComponent.builder()
            .mainApp(app)
            .build();

        // Act & Assert: Rufe alle wichtigen Provider einmal auf und prüfe auf != null
        assertNotNull(component.routing());

        // Optional: Wenn MainComponent weitere Methoden (z.B. Controller oder Services) hat, alle einmal aufrufen:
        // assertNotNull(component.loginController());
        // assertNotNull(component.mainLobbyController());
        // usw...

        // Du kannst sogar (reflection-basiert) alle Methoden aufrufen, die keine Parameter haben:
        java.lang.reflect.Method[] methods = component.getClass().getMethods();
        for (java.lang.reflect.Method method : methods) {
            if (method.getParameterCount() == 0 && !method.getReturnType().equals(void.class)) {
                Object result = null;
                try {
                    result = method.invoke(component);
                } catch (Exception e) {
                    // Damit der Test failt wenn es einen Fehler gibt
                    fail("Invocation of method " + method.getName() + " failed: " + e.getMessage());
                }
                assertNotNull(result, "Provider " + method.getName() + " liefert null!");
            }
        }
    }
}