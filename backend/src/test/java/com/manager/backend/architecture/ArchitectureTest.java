package com.manager.backend.architecture;

import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

@AnalyzeClasses(packages = "com.manager.backend")
class ArchitectureTest {

    @ArchTest
    static final ArchRule accounts_must_not_depend_on_auth_internals =
            noClasses()
                    .that().resideInAnyPackage("..accounts..")
                    .should().dependOnClassesThat()
                    .resideInAnyPackage(
                            "..auth.entity..",
                            "..auth.repository.."
                    )
                    .allowEmptyShould(true);

    @ArchTest
    static final ArchRule auth_must_not_depend_on_accounts =
            noClasses()
                    .that().resideInAnyPackage("..auth..")
                    .should().dependOnClassesThat()
                    .resideInAnyPackage("..accounts..")
                    .allowEmptyShould(true);
}
