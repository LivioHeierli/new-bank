package ch.bbw.web.dto;

import java.time.Instant;

/** Auszahlung. amount in Millirappen (muss > 0 sein), date optional wie bei der Einzahlung. */
public record WithdrawRequest(long amount, Instant date) {
}