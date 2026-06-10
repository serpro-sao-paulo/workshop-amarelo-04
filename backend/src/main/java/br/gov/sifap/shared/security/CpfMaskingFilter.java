package br.gov.sifap.shared.security;

import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.filter.Filter;
import ch.qos.logback.core.spi.FilterReply;

import java.util.regex.Pattern;

/**
 * Logback filter that blocks log messages containing unmasked CPF numbers.
 * A CPF pattern is: 11 consecutive digits, or digits separated by . and -
 * (e.g., 123.456.789-00 or 12345678900).
 *
 * This ensures Constitution Principle V (REQ-SEC-001) is enforced at runtime:
 * no CPF in plain text leaks through logs.
 *
 * Attach this filter to all appenders in logback-spring.xml.
 * T043.
 */
public class CpfMaskingFilter extends Filter<ILoggingEvent> {

    /** Matches 11 bare digits (no separators) OR formatted CPF with . and - */
    private static final Pattern CPF_PATTERN = Pattern.compile(
            "\\b\\d{3}\\.\\d{3}\\.\\d{3}-\\d{2}\\b|(?<![\\d])\\d{11}(?![\\d])");

    @Override
    public FilterReply decide(ILoggingEvent event) {
        if (event.getFormattedMessage() != null
                && CPF_PATTERN.matcher(event.getFormattedMessage()).find()) {
            return FilterReply.DENY;
        }
        return FilterReply.NEUTRAL;
    }
}
