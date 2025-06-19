package de.uniks.stp25.settletp.util;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import retrofit2.HttpException;

/**
 * ErrorHandler is a utility class that provides a way to handle errors flexibly. It allows you to
 * define custom error handlers for specific HTTP status codes and error types. If no specific
 * handler is defined, it will use a default handler.
 */
public class ErrorHandler {

    public static final AppLogger log = AppLogger.of(ErrorHandler.class);

    // maps http errors
    private final Map<Integer, Consumer<HttpException>> httpErrorHandlers = new HashMap<>();
    // maps another error type (like IOException, UnknownHostException)
    private final Map<Class<? extends Throwable>, Consumer<Throwable>> errorTypeHandlers = new HashMap<>();
    // default error handler
    private Consumer<Throwable> defaultErrorHandler = throwable -> {
        // Default error handling
        log.error("EH", "Default exception handling: " + throwable.getMessage(), throwable);
    };

    public static ErrorHandler create() {
        return new ErrorHandler();
    }

    /**
     * Adds a custom error handler for a specific HTTP status code.
     *
     * @param httpCode The HTTP status code to handle.
     * @param handler  The handler to execute when the specified HTTP status code is encountered.
     * @return The current instance of ErrorHandler for method chaining.
     */
    public ErrorHandler on(int httpCode, Consumer<HttpException> handler) {
        httpErrorHandlers.put(httpCode, handler);
        return this;
    }

    /**
     * Adds a custom error handler for a specific error type.
     *
     * @param type    The class of the error type to handle.
     * @param handler The handler to execute when the specified error type is encountered.
     * @param <T>     The type of the error.
     * @return The current instance of ErrorHandler for method chaining.
     */
    @SuppressWarnings("unchecked") // warning unnecessary, as we ensure type safety
    public <T extends Throwable> ErrorHandler onErrorType(Class<T> type, Consumer<T> handler) {
        errorTypeHandlers.put(type, (Consumer<Throwable>) handler);
        return this;
    }

    /**
     * Sets the default error handler to be used when no specific handler is defined for an error.
     *
     * @param handler The default handler to execute for unhandled errors.
     * @return The current instance of ErrorHandler for method chaining.
     */
    public ErrorHandler defaultHandler(Consumer<Throwable> handler) {
        this.defaultErrorHandler = handler;
        return this;
    }

    /**
     * Handles the given error by executing the appropriate handler based on its type or HTTP status
     * code.
     *
     * @param error The error to handle.
     */
    public void handle(Throwable error) {
        if (!(error instanceof HttpException httpException)) {
            if (errorTypeHandlers.containsKey(error.getClass())) {
                Consumer<Throwable> handler = errorTypeHandlers.get(error.getClass());
                handler.accept(error);
            } else {
                defaultErrorHandler.accept(error);
            }
            return;
        }
        int httpCode = httpException.code();
        if (!httpErrorHandlers.containsKey(httpCode)) {
            defaultErrorHandler.accept(error);
            return;
        }
        Consumer<HttpException> handler = httpErrorHandlers.get(httpCode);
        handler.accept(httpException);

    }

}
