package vn.foffice.backend.abstraction;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;

/**
 * Standard API response wrapper.
 *
 * <p>Encapsulates a payload, message, and HTTP-like status to provide a consistent
 * structure for REST responses.</p>
 *
 * @param <T> the type of the wrapped payload
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class BaseResponse<T> {
    T data;
    String message;
    int status;

    /**
     * Builds a 200-success response with the given payload.
     */
    public static <T> BaseResponse<T> buildSuccess(T data) {
        return BaseResponse.<T>builder()
                .data(data)
                .status(200)
                .message("success")
                .build();
    }

    /**
     * Builds a 204-success response without a payload.
     */
    public static BaseResponse<Void> buildSuccess() {
        return BaseResponse.<Void>builder()
                .status(204)
                .message("success")
                .build();
    }

    /**
     * Builds a 201-created response with the given payload.
     */
    public static <T> BaseResponse<T> buildCreatedSuccess(T data) {
        return BaseResponse.<T>builder()
                .status(201)
                .message("create success")
                .data(data)
                .build();
    }
}
