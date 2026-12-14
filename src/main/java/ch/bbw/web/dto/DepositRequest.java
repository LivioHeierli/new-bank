package ch.bbw.web.dto;

import java.time.Instant;

/**
 * Einzahlung. amount in Millirappen (muss > 0 sein).
 * date ist optional (ISO-8601, z.B. 2030-01-31T12:00:00Z); fehlt es, gilt "jetzt".
 */
public record DepositRequest(long amount, Instant date) {
}