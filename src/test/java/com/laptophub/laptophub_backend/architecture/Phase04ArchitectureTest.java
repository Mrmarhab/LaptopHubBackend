package com.laptophub.laptophub_backend.architecture;

import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
class Phase04ArchitectureTest {
    private static final String ROOT="com.laptophub.laptophub_backend";
    private static final com.tngtech.archunit.core.domain.JavaClasses CLASSES=new ClassFileImporter().withImportOption(new ImportOption.DoNotIncludeTests()).importPackages(ROOT);
    @Test void controllersDoNotAccessRepositoriesDirectly() {
        noClasses().that().resideInAnyPackage("..user.controller..","..address.controller..","..location.controller..").should().dependOnClassesThat().resideInAnyPackage("..repository..").check(CLASSES);
    }
    @Test void locationDoesNotDependOnCustomerModules() {
        noClasses().that().resideInAPackage("..location..").should().dependOnClassesThat().resideInAnyPackage("..user..","..address..","..auth..").check(CLASSES);
    }
    @Test void entitiesDoNotDependOnControllersOrServices() {
        noClasses().that().resideInAnyPackage("..user.entity..","..address.entity..","..location.entity..").should().dependOnClassesThat().resideInAnyPackage("..controller..","..service..").check(CLASSES);
    }
    @Test void authDoesNotDependOnAddressOrLocation() {
        noClasses().that().resideInAPackage("..auth..").should().dependOnClassesThat().resideInAnyPackage("..address..","..location..").check(CLASSES);
    }
}
