package lk.homefix.common.dto;

import java.time.Instant;
import java.util.List;

/**
 * Stable JSON error envelope returned by every HomeFix REST API failure.
 *
 * @param timestamp time at which the error was created
 * @param status HTTP status code
 * @param error short HTTP error name
 * @param code application-specific error identifier
 * @param message human-readable explanation
 * @param path request path that failed
 * @param details optional field or validation details
 */
public record ApiError(
        Instant timestamp,
        int status,
        String error,
        String code,
        String message,
        String path,
        List<String> details
) {
}
