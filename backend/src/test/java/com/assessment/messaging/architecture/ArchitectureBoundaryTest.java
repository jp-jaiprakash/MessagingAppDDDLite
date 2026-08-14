package com.assessment.messaging.architecture;

import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/**
 * Enforces the DDD-lite dependency direction from DESIGN.md 3: the domain layer
 * must stay a plain-Java model that infra/app/interface layers depend on, never
 * the reverse, and never on Spring/JPA/WebSocket -- that's what lets the ordering
 * invariant be unit-tested with no Spring context, and lets Conversation move to
 * its own service later without dragging JPA or WebSocket code with it.
 */
class ArchitectureBoundaryTest {

    private static final com.tngtech.archunit.core.domain.JavaClasses CLASSES =
            new ClassFileImporter().importPackages("com.assessment.messaging");

    @Test
    void domain_has_no_spring_jpa_or_websocket_imports() {
        ArchRule rule = noClasses().that().resideInAPackage("..domain..")
                .should().dependOnClassesThat()
                .resideInAnyPackage("org.springframework..", "jakarta.persistence..");

        rule.check(CLASSES);
    }

    @Test
    void domain_does_not_depend_on_outer_layers() {
        ArchRule rule = noClasses().that().resideInAPackage("..domain..")
                .should().dependOnClassesThat()
                .resideInAnyPackage(
                        "..application..",
                        "..infrastructure..",
                        "..interfaces..");

        rule.check(CLASSES);
    }
}
