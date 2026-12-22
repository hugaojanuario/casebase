package dev.casebase.knowledge;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import jakarta.persistence.Entity;

@AnalyzeClasses(packages = "dev.casebase.knowledge", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    @ArchTest
    static final ArchRule controllersAreEntryPoints = noClasses().that().resideOutsideOfPackage("..controller..")
        .should().dependOnClassesThat().resideInAPackage("..controller..");

    @ArchTest
    static final ArchRule repositoriesAreUsedByServices = noClasses().that()
        .resideInAnyPackage("..controller..", "..dtos..", "..enums..")
        .should().dependOnClassesThat().resideInAPackage("..repository..");

    @ArchTest
    static final ArchRule infraDoesNotKnowTheDomain = noClasses().that().resideInAPackage("..infra..")
        .should().dependOnClassesThat().resideInAPackage("dev.casebase.knowledge.domain..");

    @ArchTest
    static final ArchRule entitiesAreFreeOfSpring = noClasses().that().areAnnotatedWith(Entity.class)
        .should().dependOnClassesThat().resideInAPackage("org.springframework..");

    @ArchTest
    static final ArchRule servicesDoNotKnowTheWeb = noClasses().that().resideInAPackage("..service..")
        .should().dependOnClassesThat().resideInAnyPackage("org.springframework.web..", "jakarta.servlet..");

    @ArchTest
    static final ArchRule dtosAreRecords = classes().that().haveSimpleNameEndingWith("Dto").should().beRecords();
}
