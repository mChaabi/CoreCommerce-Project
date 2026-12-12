package OpenStore.OpenStore.dto;

import java.time.LocalDateTime;
import java.util.Map;

public final class ErrorDtos {

    private ErrorDtos() {}

    public record ApiErrorResponse(
            int status,
            String error,
            String message,
            String path,
            LocalDateTime timestamp,
            Map<String, String> fieldErrors
    ) {}
}
