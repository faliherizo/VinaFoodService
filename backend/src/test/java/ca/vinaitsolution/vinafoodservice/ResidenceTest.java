package ca.vinaitsolution.vinafoodservice;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ExceptionMetier;
import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTag;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;

import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;

/**
 * « Une responsabilité = un paquet » (ADR 0002, guide DDD/Clean/CQRS) : le suffixe d'une classe impose son paquet, et le
 * paquet n'accepte que ses suffixes. Seules les classes de premier niveau sont contrôlées (les types imbriqués suivent leur hôte).
 */
@ArchTag("architecture")
@AnalyzeClasses(packages = ArchitectureTest.RACINE, importOptions = ImportOption.DoNotIncludeTests.class)
class ResidenceTest {

    /** Suffixe ou préfixe → fins de paquet admises. */
    private static final Map<Predicate<String>, List<String>> SUFFIXE_VERS_PAQUET = Map.ofEntries(
            Map.entry(nom -> nom.endsWith("Controller"), List.of(".api.controller")),
            Map.entry(nom -> nom.endsWith("Demande") || nom.endsWith("Reponse"), List.of(".api.dto")),
            Map.entry(nom -> nom.endsWith("Traducteur"), List.of(".api.traducteur")),
            Map.entry(nom -> nom.endsWith("Commande"), List.of(".application.commande")),
            Map.entry(nom -> nom.endsWith("Requete"), List.of(".application.requete")),
            Map.entry(nom -> nom.endsWith("Gestionnaire"), List.of(".application.commande.gestionnaire",
                    ".application.requete.gestionnaire")),
            Map.entry(nom -> nom.endsWith("Vue"), List.of(".application.vue")),
            Map.entry(nom -> nom.endsWith("Validator") || nom.endsWith("Validee"), List.of(".application.validator")),
            Map.entry(nom -> nom.endsWith("Repository"), List.of(".domaine.port")),
            Map.entry(nom -> nom.endsWith("Adaptateur"), List.of(".adaptateur")),
            Map.entry(nom -> nom.endsWith("Enregistrement"), List.of(".infrastructure.persistance.enregistrement")),
            Map.entry(nom -> nom.endsWith("Depot"), List.of(".infrastructure.persistance.depot")),
            Map.entry(nom -> nom.endsWith("Jpa"), List.of(".infrastructure.persistance.jpa")),
            Map.entry(nom -> nom.endsWith("Sql"), List.of(".infrastructure.persistance.sql")),
            Map.entry(nom -> nom.endsWith("Mappeur"), List.of(".api.mappeur", ".application.mappeur",
                    ".infrastructure.persistance.mappeur")),
            Map.entry(nom -> nom.endsWith("Ecouteur"), List.of(".infrastructure.evenement")),
            Map.entry(nom -> nom.startsWith("Configuration"), List.of(".infrastructure.config")),
            Map.entry(nom -> nom.startsWith("ReglesAcces"), List.of(".infrastructure.securite")),
            Map.entry(nom -> nom.startsWith("Proprietes"), List.of(".infrastructure.proprietes")),
            Map.entry(nom -> nom.startsWith("Politique"), List.of(".domaine.politique")));

    /** Fin de paquet → noms admis. */
    private static final Map<String, Predicate<String>> PAQUET_VERS_SUFFIXE = Map.ofEntries(
            Map.entry(".api.controller", nom -> nom.endsWith("Controller")),
            Map.entry(".api.dto", nom -> nom.endsWith("Demande") || nom.endsWith("Reponse")),
            Map.entry(".api.mappeur", nom -> nom.endsWith("Mappeur")),
            Map.entry(".api.traducteur", nom -> nom.endsWith("Traducteur")),
            Map.entry(".application.commande", nom -> nom.endsWith("Commande")),
            Map.entry(".application.requete", nom -> nom.endsWith("Requete")),
            Map.entry(".gestionnaire", nom -> nom.endsWith("Gestionnaire")),
            Map.entry(".application.vue", nom -> nom.endsWith("Vue")),
            Map.entry(".application.validator", nom -> nom.endsWith("Validator") || nom.endsWith("Validee")
                    || nom.endsWith("Validation")),
            Map.entry(".application.critere", nom -> nom.startsWith("Criteres") || nom.startsWith("ChampTri")
                    || nom.startsWith("Curseur")),
            Map.entry(".domaine.port", nom -> nom.endsWith("Repository")),
            Map.entry(".domaine.politique", nom -> nom.startsWith("Politique")),
            Map.entry(".adaptateur", nom -> nom.endsWith("Adaptateur")),
            Map.entry(".infrastructure.persistance.enregistrement", nom -> nom.endsWith("Enregistrement")),
            Map.entry(".infrastructure.persistance.depot", nom -> nom.endsWith("Depot")),
            Map.entry(".infrastructure.persistance.jpa", nom -> nom.endsWith("Jpa")),
            Map.entry(".infrastructure.persistance.mappeur", nom -> nom.endsWith("Mappeur")),
            Map.entry(".infrastructure.persistance.sql", nom -> nom.endsWith("Sql")),
            Map.entry(".infrastructure.evenement", nom -> nom.endsWith("Ecouteur")),
            Map.entry(".infrastructure.config", nom -> nom.startsWith("Configuration")),
            Map.entry(".infrastructure.proprietes", nom -> nom.startsWith("Proprietes")));

    private static final List<String> PAQUETS_D_INTERFACES = List.of(".domaine.port", ".application.port");
    private static final List<String> PAQUETS_DE_RECORDS = List.of(".application.commande", ".application.requete",
            ".application.vue", ".api.dto", ".infrastructure.persistance.enregistrement", ".infrastructure.proprietes");

    @ArchTest
    static final ArchRule suffixeImposeLePaquet = classes().that(dePremierNiveau())
            .should(new ArchCondition<>("résider dans le paquet de sa responsabilité") {
                @Override
                public void check(JavaClass classe, ConditionEvents evenements) {
                    SUFFIXE_VERS_PAQUET.forEach((suffixe, paquets) -> {
                        if (suffixe.test(classe.getSimpleName())
                                && paquets.stream().noneMatch(classe.getPackageName()::endsWith)) {
                            evenements.add(SimpleConditionEvent.violated(classe, classe.getName() + " devrait résider dans "
                                    + paquets));
                        }
                    });
                }
            });

    @ArchTest
    static final ArchRule paquetNAccepteQueSesSuffixes = classes().that(dePremierNiveau())
            .should(new ArchCondition<>("porter un nom admis par son paquet") {
                @Override
                public void check(JavaClass classe, ConditionEvents evenements) {
                    PAQUET_VERS_SUFFIXE.forEach((paquet, admis) -> {
                        if (classe.getPackageName().endsWith(paquet) && !admis.test(classe.getSimpleName())) {
                            evenements.add(SimpleConditionEvent.violated(classe, classe.getName()
                                    + " n'a pas un nom admis dans " + paquet));
                        }
                    });
                }
            });

    @ArchTest
    static final ArchRule portsSontDesInterfaces = classes().that(dePremierNiveau())
            .and(dansUnDe(PAQUETS_D_INTERFACES)).should().beInterfaces();

    @ArchTest
    static final ArchRule messagesSontDesRecords = classes().that(dePremierNiveau())
            .and(dansUnDe(PAQUETS_DE_RECORDS)).should().beRecords();

    @ArchTest
    static final ArchRule exceptionsSontMetier = classes().that(dePremierNiveau())
            .and().resideInAPackage("..domaine.exception..").should().beAssignableTo(ExceptionMetier.class)
            .orShould().beAssignableTo(Record.class);

    private static DescribedPredicate<JavaClass> dePremierNiveau() {
        return DescribedPredicate.describe("de premier niveau", classe -> classe.getEnclosingClass().isEmpty()
                && !classe.isAnonymousClass() && !classe.getSimpleName().equals("package-info"));
    }

    private static DescribedPredicate<JavaClass> dansUnDe(List<String> paquets) {
        return DescribedPredicate.describe("dans " + paquets,
                classe -> paquets.stream().anyMatch(classe.getPackageName()::endsWith));
    }
}
