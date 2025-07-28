package de.uniks.stp25.settletp.mocking;

import io.reactivex.rxjava3.core.*;
import okhttp3.*;
import retrofit2.*;
import retrofit2.Response;

public class MockingUtil {


    public static <T> Observable<T> success(T body) {
        return Observable.just(body);
    }

    public static <T> Observable<T> error(String msg, String err, Integer code) {
        return error(msg, err, code, "");
    }

    public static <T> Observable<T> error(String msg, String err, Integer code, String errorCode) {
        String body = String.join("", "{\"message\":\"", msg, "\",\"error\":\"", err,
            "\",\"statusCode\":", code.toString(), ",\"errorCode\":\"", errorCode, "\"}");
        return Observable.error(new HttpException(Response.error(code,
            ResponseBody.Companion.create(body, MediaType.get("application/json")))));
    }
}
