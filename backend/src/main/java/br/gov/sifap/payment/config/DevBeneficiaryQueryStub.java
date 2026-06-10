package br.gov.sifap.payment.config;

import br.gov.sifap.payment.spi.BeneficiaryQuery;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Dev-only stub for BeneficiaryQuery.
 * Active on all profiles except prod.
 */
@Configuration
@Profile("!prod")
class DevBeneficiaryQueryStub {

    @Bean
    BeneficiaryQuery beneficiaryQueryStub() {
        return new BeneficiaryQuery() {
            @Override
            public Optional<BeneficiaryView> findByCpf(String cpf) {
                return Optional.of(new BeneficiaryView(
                        cpf, "A", 15, 0,
                        BigDecimal.valueOf(300), "0001"));
            }

            @Override
            public Optional<SocialProgramView> getProgram(String programCode) {
                return Optional.of(new SocialProgramView(
                        programCode == null ? "0001" : programCode,
                        "A",
                        BigDecimal.valueOf(1412.00),
                        BigDecimal.ZERO));
            }
        };
    }
}
