package de.uniks.stp25.settletp.util;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import retrofit2.HttpException;

class ErrorHandlerTest {

    ErrorHandler errorHandler;

    @BeforeEach
    void setUp() {
        errorHandler = new ErrorHandler();
    }

    @Test
    void testOnHttpErrorHandlerIsCalled() {
        AtomicBoolean called = new AtomicBoolean(false);

        // Arrange: add handler for HTTP 401
        errorHandler.on(401, ex -> called.set(true));

        // Create mock HttpException with code 401
        HttpException httpException = mock(HttpException.class);
        when(httpException.code()).thenReturn(401);

        // Act
        errorHandler.handle(httpException);

        // Assert
        assertTrue(called.get(), "HTTP 401 handler should be called");
    }

    @Test
    void testOnHttpErrorHandlerNotFoundFallsToDefault() {
        AtomicBoolean defaultCalled = new AtomicBoolean(false);

        // Arrange: only default handler
        errorHandler.defaultHandler(e -> defaultCalled.set(true));

        // Create mock HttpException with code 404 (no handler registered for 404)
        HttpException httpException = mock(HttpException.class);
        when(httpException.code()).thenReturn(404);

        // Act
        errorHandler.handle(httpException);

        // Assert
        assertTrue(defaultCalled.get(), "Default handler should be called for unknown HTTP code");
    }

    @Test
    void testOnErrorTypeHandlerIsCalled() {
        AtomicBoolean called = new AtomicBoolean(false);

        // Arrange: add handler for IOException
        errorHandler.onErrorType(IOException.class, ex -> called.set(true));

        // Act
        errorHandler.handle(new IOException("Test IO"));

        // Assert
        assertTrue(called.get(), "IOException handler should be called");
    }

    @Test
    void testOnErrorTypeHandlerNotFoundFallsToDefault() {
        AtomicBoolean defaultCalled = new AtomicBoolean(false);

        // Arrange: only default handler
        errorHandler.defaultHandler(e -> defaultCalled.set(true));

        // Act with unknown error type
        errorHandler.handle(new IllegalArgumentException("Unknown error"));

        // Assert
        assertTrue(defaultCalled.get(), "Default handler should be called for unknown error type");
    }

    @Test
    void testDefaultHandlerIsUsedWhenNoHandlersDefined() {
        AtomicBoolean defaultCalled = new AtomicBoolean(false);

        // Arrange: only default handler
        errorHandler.defaultHandler(e -> defaultCalled.set(true));

        // Act with random exception
        errorHandler.handle(new RuntimeException("Random"));

        // Assert
        assertTrue(defaultCalled.get(),
            "Default handler should be called when no handlers are registered");
    }

    @Test
    void testChainingOnHttpAndErrorTypeAndDefaultHandler() {
        AtomicBoolean httpCalled = new AtomicBoolean(false);
        AtomicBoolean errorTypeCalled = new AtomicBoolean(false);
        AtomicBoolean defaultCalled = new AtomicBoolean(false);

        errorHandler
            .on(403, ex -> httpCalled.set(true))
            .onErrorType(IllegalStateException.class, ex -> errorTypeCalled.set(true))
            .defaultHandler(e -> defaultCalled.set(true));

        // HTTP handler test
        HttpException httpException = mock(HttpException.class);
        when(httpException.code()).thenReturn(403);
        errorHandler.handle(httpException);
        assertTrue(httpCalled.get(), "HTTP 403 handler should be called");

        // Exception type handler test
        errorHandler.handle(new IllegalStateException("oops"));
        assertTrue(errorTypeCalled.get(), "IllegalStateException handler should be called");

        // Unknown error → default
        errorHandler.handle(new UnsupportedOperationException("not supported"));
        assertTrue(defaultCalled.get(),
            "Default handler should be called for unsupported exception");
    }

    @Test
    void testDefaultHandlerIsUsedIfNoHandlerAndNoCode() {
        AtomicBoolean defaultCalled = new AtomicBoolean(false);
        errorHandler.defaultHandler(e -> defaultCalled.set(true));

        // Provide exception that is not HttpException and no handler
        errorHandler.handle(new Exception("Test Exception"));

        assertTrue(defaultCalled.get(), "Default handler should be called for unknown error");
    }
}
