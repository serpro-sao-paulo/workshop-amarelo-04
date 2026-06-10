package br.gov.sifap.payment;

import br.gov.sifap.SifapApplication;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

/**
 * Verifies that the payment module's internal packages (domain, service, repository)
 * are not accessible from outside the module boundary.
 *
 * Uses ApplicationModules.verify() for Spring Modulith boundary check (no Spring context needed).
 * Uses ArchUnit for compile-time import rules.
 * Constitution Principle IV: Modular Monolith Boundaries.
 *
 * source_legacy: plan.md §Modular Monolith · T041.
 */
@DisplayName("Payment Module — Boundary Enforcement (Constitution IV)")
class ModularityTest {

    /**
     * Spring Modulith structural verification — checks that module boundaries are respected
     * according to the package structure under br.gov.sifap.
     * Does NOT start Spring or require a datasource.
     */
    @Test
    @DisplayName("Spring Modulith module boundaries are satisfied")
    void springModulithBoundariesAreValid() {
        ApplicationModules.of(SifapApplication.class).verify();
    }

    /**
     * No class outside br.gov.sifap.payment may depend on
     * br.gov.sifap.payment.domain, .service, or .repository.
     * Only br.gov.sifap.payment.api and br.gov.sifap.payment.spi are public.
     */
    @Test
    @DisplayName("Domain, service and repository packages must not be accessed from outside payment module")
    void internalPackagesAreNotAccessedFromOutside() {
        JavaClasses classes = new ClassFileImporter()
                .importPackages("br.gov.sifap");

        ArchRuleDefinition.noClasses()
                .that().resideOutsideOfPackage("br.gov.sifap.payment..")
                .should().accessClassesThat()
                .resideInAPackage("br.gov.sifap.payment.domain..")
                .check(classes);

        ArchRuleDefinition.noClasses()
                .that().resideOutsideOfPackage("br.gov.sifap.payment..")
                .should().accessClassesThat()
                .resideInAPackage("br.gov.sifap.payment.service..")
                .check(classes);

        ArchRuleDefinition.noClasses()
                .that().resideOutsideOfPackage("br.gov.sifap.payment..")
                .should().accessClassesThat()
                .resideInAPackage("br.gov.sifap.payment.repository..")
                .check(classes);
    }

    /**
     * @Transactional must only appear on service-layer classes, never on repositories or controllers.
     * Constitution Quality Gate.
     */
    @Test
    @DisplayName("@Transactional must only appear on service classes — not repositories or controllers")
    void transactionalOnlyOnServiceLayer() {
        JavaClasses classes = new ClassFileImporter()
                .importPackages("br.gov.sifap");

        ArchRuleDefinition.noClasses()
                .that().resideInAPackage("br.gov.sifap.payment.repository..")
                .or().resideInAPackage("br.gov.sifap.payment.api..")
                .should().beAnnotatedWith(org.springframework.transaction.annotation.Transactional.class)
                .check(classes);
    }
}
