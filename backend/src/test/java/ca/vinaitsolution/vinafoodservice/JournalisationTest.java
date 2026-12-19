package ca.vinaitsolution.vinafoodservice;

import ca.vinaitsolution.vinafoodservice.commun.api.controller.TraitementErreursController;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.journal.ContexteJournal;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTag;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/** Règles exécutables du journal applicatif (MT-02 bis, règle 6 ; normes §3.4). */
@ArchTag("architecture")
@AnalyzeClasses(packages = ArchitectureTest.RACINE, importOptions = ImportOption.DoNotIncludeTests.class)
class JournalisationTest {

    @ArchTest
    static final ArchRule aucuneSortieStandard = noClasses().should().accessField(System.class, "out")
            .orShould().accessField(System.class, "err").orShould().callMethod(Throwable.class, "printStackTrace")
            .because("le journal applicatif passe par SLF4J (normes §3.4)");

    @ArchTest
    static final ArchRule aucunJournalisationJdk = noClasses().should().dependOnClassesThat().resideInAPackage("java.util.logging..")
            .because("SLF4J 2 + Logback seulement");

    @ArchTest
    static final ArchRule leDomaineNeJournalisePas = noClasses().that().resideInAPackage("..domaine..")
            .should().dependOnClassesThat().resideInAPackage("org.slf4j..")
            .because("le domaine ne journalise pas (normes §3.4)");

    @ArchTest
    static final ArchRule lApiNeJournalisePas = noClasses().that().resideInAPackage("..api..")
            .and().doNotHaveFullyQualifiedName(TraitementErreursController.class.getName())
            .should().dependOnClassesThat().resideInAPackage("org.slf4j..")
            .because("seul TraitementErreursController journalise côté API");

    @ArchTest
    static final ArchRule leContexteNePasseQueParContexteJournal = noClasses().that()
            .doNotHaveFullyQualifiedName(ContexteJournal.class.getName()).and().doNotHaveFullyQualifiedName(ContexteJournal.Portee.class.getName())
            .should().dependOnClassesThat().haveFullyQualifiedName("org.slf4j.MDC")
            .because("le MDC n'est manipulé qu'en portées qui rétablissent l'état (MT-02 bis, règle 1)");
}
