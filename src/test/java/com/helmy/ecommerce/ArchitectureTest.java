package com.helmy.ecommerce;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import jakarta.persistence.Entity;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.RestController;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.*;

class ArchitectureTest {
    private static final JavaClasses CLASSES = new ClassFileImporter()
            .withImportOption(new ImportOption.DoNotIncludeTests())
            .importPackages("com.helmy.ecommerce");

    @Test
    void controllersDoNotDependOnRepositoriesOrPersistenceEntities() {
        noClasses().that().areAnnotatedWith(RestController.class).should()
                .dependOnClassesThat().haveSimpleNameEndingWith("Repository").check(CLASSES);
        noClasses().that().areAnnotatedWith(RestController.class).should()
                .dependOnClassesThat().areAnnotatedWith(Entity.class).check(CLASSES);
    }

    @Test
    void sharedCodeDoesNotDependOnBusinessModules() {
        noClasses().that().resideInAPackage("..common..").should()
                .dependOnClassesThat().resideInAnyPackage("..auth..", "..user..", "..catalog..", "..cart..",
                        "..wishlist..", "..order..", "..payment..", "..promotion..", "..audit..", "..notification..", "..reporting..").check(CLASSES);
    }

    @Test
    void domainModulesDoNotDependOnAuthenticationInternals() {
        noClasses().that().resideInAnyPackage("..user..", "..catalog..", "..cart..", "..wishlist..", "..order..",
                        "..payment..", "..promotion..", "..audit..", "..notification..", "..reporting..").should()
                .dependOnClassesThat().resideInAPackage("..auth..").check(CLASSES);
    }

    @Test
    void repositoriesAreOwnedByTheirDomainExceptIdentitySessionCoordination() {
        classes().should(new ArchCondition<>("access repositories only in their domain or the identity boundary") {
            @Override
            public void check(JavaClass source, ConditionEvents events) {
                source.getDirectDependenciesFromSelf().forEach(dependency -> {
                    JavaClass target = dependency.getTargetClass();
                    if (target.getPackageName().startsWith("com.helmy.ecommerce")
                            && target.getSimpleName().endsWith("Repository")
                            && !source.getPackageName().equals(target.getPackageName())
                            && !(source.getPackageName().equals("com.helmy.ecommerce.auth")
                            && target.getPackageName().equals("com.helmy.ecommerce.user"))) {
                        events.add(SimpleConditionEvent.violated(source, dependency.getDescription()));
                    }
                });
            }
        }).check(CLASSES);
    }
}
