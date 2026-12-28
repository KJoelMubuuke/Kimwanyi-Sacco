package org.pahappa.kimwanyi;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/** Dependencies point inwards: web and infrastructure -> application -> domain. */
@AnalyzeClasses(packages = "org.pahappa.kimwanyi", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    @ArchTest
    static final ArchRule domainIsIndependent = noClasses().that().resideInAPackage("..domain..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "..application..", "..infrastructure..", "..web..", "org.hibernate..", "javax.faces..", "javax.servlet..");

    @ArchTest
    static final ArchRule applicationDependsOnlyOnTheDomain = noClasses().that().resideInAPackage("..application..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "..infrastructure..", "..web..", "org.hibernate..", "javax..");

    @ArchTest
    static final ArchRule webDoesNotTouchTheDatabase = noClasses().that().resideInAPackage("..web..")
            .should().dependOnClassesThat().resideInAnyPackage("..infrastructure.persistence..", "org.hibernate..");
}
