package br.gov.sifap.payment.unit;

import br.gov.sifap.shared.security.CpfMaskingFilter;
import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.spi.FilterReply;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies that CpfMaskingFilter blocks any log message containing a CPF.
 * Constitution Principle V · REQ-SEC-001 · T043.
 */
@DisplayName("CpfMaskingFilter — No CPF in plain text logs (REQ-SEC-001)")
class CpfMaskingFilterTest {

    private final CpfMaskingFilter filter = new CpfMaskingFilter();

    @ParameterizedTest(name = "Message containing CPF [{0}] should be DENIED")
    @ValueSource(strings = {
        "Found CPF 12345678901 in request",         // bare 11 digits
        "Beneficiario CPF: 123.456.789-00 found",  // formatted
        "cpf=98765432100 status=A"                  // bare in context
    })
    @DisplayName("Log with CPF is DENIED")
    void messageWithCpfIsDenied(String message) {
        var event = Mockito.mock(ILoggingEvent.class);
        Mockito.when(event.getFormattedMessage()).thenReturn(message);
        assertThat(filter.decide(event)).isEqualTo(FilterReply.DENY);
    }

    @Test
    @DisplayName("Log without CPF is NEUTRAL (passes through)")
    void messageWithoutCpfIsNeutral() {
        var event = Mockito.mock(ILoggingEvent.class);
        Mockito.when(event.getFormattedMessage())
               .thenReturn("Payment GENERATED for competence 202601, status OK");
        assertThat(filter.decide(event)).isEqualTo(FilterReply.NEUTRAL);
    }

    @Test
    @DisplayName("Masked CPF (***.***.NNN-DD) passes through — not a plain CPF")
    void maskedCpfIsNeutral() {
        var event = Mockito.mock(ILoggingEvent.class);
        Mockito.when(event.getFormattedMessage())
               .thenReturn("Payment for ***.678.901-** generated");
        // masked value has fewer digits — should not match the 11-digit pattern
        assertThat(filter.decide(event)).isEqualTo(FilterReply.NEUTRAL);
    }
}
