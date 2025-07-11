package de.uniks.stp25.settletp.util;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.io.IOException;
import java.util.concurrent.atomic.AtomicBoolean;
import okhttp3.MediaType;
import okhttp3.ResponseBody;
import org.junit.jupiter.api.Test;
import retrofit2.HttpException;
import retrofit2.Response;

class ErrorHandlerTest {

    @Test
    void testSpecificHttpCodeHandlerIsUsed() {
        AtomicBoolean called = new AtomicBoolean(false);

        ErrorHandler handler = ErrorHandler.create()
            .on(404, e -> called.set(true));

        handler.handle(newHttpException(404));

        assertTrue(called.get());
    }

    @Test
    void testErrorTypeHandlerOverridesDefault() {
        AtomicBoolean typeCalled = new AtomicBoolean(false);
        AtomicBoolean defaultCalled = new AtomicBoolean(false);

        ErrorHandler eh = ErrorHandler.create()
            .onErrorType(IOException.class, err -> typeCalled.set(true))
            .defaultHandler(err -> defaultCalled.set(true));

        eh.handle(new IOException("boom"));

        assertTrue(typeCalled.get());
        assertFalse(defaultCalled.get());
    }

    @Test
    void testDefaultHandlerWhenNoMatch() {
        AtomicBoolean defaultCalled = new AtomicBoolean(false);

        ErrorHandler eh = ErrorHandler.create()
            .defaultHandler(err -> defaultCalled.set(true));

        eh.handle(newHttpException(500));

        assertTrue(defaultCalled.get());
    }

    private static HttpException newHttpException(int code) {
        Response<?> resp = Response.error(code,
            ResponseBody.create("{}", MediaType.get("application/json")));
        return new HttpException(resp);
    }
}

