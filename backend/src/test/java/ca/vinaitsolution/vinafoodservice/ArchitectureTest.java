package ca.vinaitsolution.vinafoodservice;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.RegistrePlateforme;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.PartBudget;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.OffreId;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.PrefactureId;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.TaxeId;
import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaAccess;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.domain.JavaMethodCall;
import com.tngtech.archunit.core.domain.JavaModifier;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTag;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import org.springframework.context.annotation.Profile;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

/** Règles d'architecture exécutables (architecture logicielle §3, normes §1 et §4) : 0 violation, jamais affaiblies. */
@ArchTag("architecture")
@AnalyzeClasses(packages = ArchitectureTest.RACINE, importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    static final String RACINE = "ca.vinaitsolution.vinafoodservice";
    // ADR 0020 — identifiants des données de l'éditeur, admis à la place du tenant dans les ports du catalogue (liste nominative).
    private static final List<Class<?>> IDENTIFIANTS_EDITEUR = List.of(OffreId.class, TaxeId.class, PrefactureId.class);
    private static final String COMMUN = "commun";
    private static final String JWT_ENCODER = "org.springframework.security.oauth2.jwt.JwtEncoder";
    /** ADR 0039 — seul émetteur de jetons admis hors des profils local et test. */
    private static final String EMETTEUR_SESSION_LOCALE = RACINE
            + ".identite.infrastructure.jeton.adaptateur.EmetteurSessionLocaleAdaptateur";
    private static final Set<String> SECRETS_PARTAGES = Set.of("javax.crypto.spec.SecretKeySpec",
            "com.nimbusds.jose.jwk.source.ImmutableSecret", "org.springframework.security.oauth2.jose.jws.MacAlgorithm");
    /** Ce qu'un module publie aux autres : ses ports de lecture, les vues qu'ils rendent et ses événements. */
    private static final Set<String> PAQUETS_PUBLIES = Set.of(".application.port", ".application.vue",
            ".domaine.evenement");
    private static final Set<String> CADRICIELS = Set.of("org.springframework", "tools.jackson",
            "com.fasterxml.jackson", "jakarta.");
    private static final Set<String> HORLOGES = Set.of(LocalDate.class.getName(), LocalDateTime.class.getName(),
            Instant.class.getName(), ZonedDateTime.class.getName(), OffsetDateTime.class.getName());

    // Règle 1 — le domaine ne dépend que de Java et des domaines.
    @ArchTest
    static final ArchRule domaineSansDependanceTechnique = classes().that().resideInAPackage("..domaine..")
            .should().onlyDependOnClassesThat().resideInAnyPackage("java..", RACINE + "..domaine..");

    // Règle 2 — l'application ne connaît ni l'infrastructure, ni l'API, ni le web, ni la persistance.
    @ArchTest
    static final ArchRule applicationSansInfrastructureNiWeb = noClasses().that().resideInAPackage("..application..")
            .should().dependOnClassesThat().resideInAnyPackage("..infrastructure..", "..api..",
                    "org.springframework..", "jakarta..", "tools.jackson..");

    // Règle 3 — l'API ne connaît ni l'infrastructure ni les agrégats.
    @ArchTest
    static final ArchRule apiSansInfrastructureNiAgregat = noClasses().that().resideInAPackage("..api..")
            .should().dependOnClassesThat().resideInAnyPackage("..infrastructure..", "..domaine.entite..");

    // Règle 3 bis — l'infrastructure ne dépend pas de l'API (les dépendances pointent vers l'intérieur).
    @ArchTest
    static final ArchRule infrastructureSansApi = noClasses().that().resideInAPackage("..infrastructure..")
            .should().dependOnClassesThat().resideInAPackage("..api..");

    // ADR 0195 — la part du budget n'a jamais de valeur par défaut (refus par défaut) : toute méthode d'interface qui la rend est
    // abstraite, chaque implémentation la dit elle-même ; aucune n'hérite d'un vide lu comme « tout le site ».
    @ArchTest
    static final ArchRule partDuBudgetSansDefautOuvert = methods().that().haveRawReturnType(PartBudget.class)
            .and().areDeclaredInClassesThat().areInterfaces()
            .should(new ArchCondition<>("être abstraites, sans implémentation par défaut") {
                @Override
                public void check(JavaMethod methode, ConditionEvents evenements) {
                    if (!methode.getModifiers().contains(JavaModifier.ABSTRACT)) {
                        evenements.add(SimpleConditionEvent.violated(methode, methode.getFullName() + " a une implémentation par défaut"));
                    }
                }
            });

    /**
     * Seules ces classes créent la part {@code SiteEntier} (ADR 0195) : les permissions effectives (appartenance lue et vide), le compte
     * de service de la comptabilité et le contrôle interne des budgets. Toute autre création, appel ou référence de constructeur, et
     * quelle que soit sa forme (classe abstraite, lambda, sous-type, méthode concrète), ouvrirait le site entier sans donnée positive.
     */
    static final Set<String> CREATEURS_DU_SITE_ENTIER = Set.of(
            RACINE + ".commun.application.vue.PermissionsEffectivesVue",
            RACINE + ".finance.infrastructure.config.ConfigurationComptabilite",
            RACINE + ".finance.application.critere.CriteresBudgets");

    @ArchTest
    static final ArchRule siteEntierCreeParDesClassesNommees = classes()
            .should(new ArchCondition<>("ne créer PartBudget.SiteEntier que depuis " + CREATEURS_DU_SITE_ENTIER) {
                @Override
                public void check(JavaClass classe, ConditionEvents evenements) {
                    String englobante = classe.getName().split("\\$")[0];
                    if (CREATEURS_DU_SITE_ENTIER.contains(englobante)) {
                        return;
                    }
                    Stream.<JavaAccess<?>>concat(classe.getConstructorCallsFromSelf().stream(), classe.getConstructorReferencesFromSelf().stream())
                            .filter(acces -> acces.getTargetOwner().isEquivalentTo(PartBudget.SiteEntier.class))
                            .forEach(acces -> evenements.add(SimpleConditionEvent.violated(acces, acces.getDescription())));
                }
            });

    // Règle 4 — un module ne dépend d'un autre que par ses paquets publiés ; commun ne dépend d'aucun module.
    @ArchTest
    static final ArchRule modulesIsoles = classes().that().resideInAPackage(RACINE + ".*..")
            .should(new ArchCondition<>("ne dépendre d'un autre module que par ses ports, vues ou événements") {
                @Override
                public void check(JavaClass classe, ConditionEvents evenements) {
                    classe.getDirectDependenciesFromSelf().stream()
                            .filter(dependance -> violeIsolation(classe, dependance.getTargetClass()))
                            .forEach(dependance -> evenements.add(SimpleConditionEvent.violated(dependance,
                                    dependance.getDescription())));
                }
            });

    // Règle 6 — aucune annotation de cadriciel dans le domaine.
    @ArchTest
    static final ArchRule domaineSansAnnotationDeCadriciel = noClasses().that().resideInAPackage("..domaine..")
            .should().beAnnotatedWith(DescribedPredicate.describe("une annotation de cadriciel",
                    annotation -> CADRICIELS.stream().anyMatch(annotation.getRawType().getPackageName()::startsWith)));

    // Règle 6 ter — les sockets et le TLS du JDK restent confinés au client LDAPS de l'annuaire (ADR 0045, qui n'ouvre aucun port :
    // connexion sortante vers les seuls réseaux permis) : aucun autre code n'ouvre de socket ni n'écoute un port. Le récepteur et le
    // dépôt d'échanges sortant hérités du socle sont retirés (ADR 0164).
    @ArchTest
    static final ArchRule socketsConfinesALAnnuaire = noClasses().that()
            .resideOutsideOfPackage(RACINE + ".identite.infrastructure.annuaire..")
            .should().dependOnClassesThat().resideInAPackage("javax.net..")
            .orShould().dependOnClassesThat().haveFullyQualifiedName("java.net.Socket")
            .orShould().dependOnClassesThat().haveFullyQualifiedName("java.net.ServerSocket");

    // Règle 6 quater — le SDK LDAP (UnboundID) reste confiné à l'adaptateur de l'annuaire (ADR 0045) : ni le domaine, ni l'application,
    // ni un autre adaptateur ne peuvent ouvrir une liaison LDAP en contournant la confiance à l'AC, la vérification du nom d'hôte, les
    // réseaux et ports permis et le sémaphore.
    @ArchTest
    static final ArchRule sdkLdapConfineALAnnuaire = noClasses().that()
            .resideOutsideOfPackage(RACINE + ".identite.infrastructure.annuaire..")
            .should().dependOnClassesThat().resideInAPackage("com.unboundid..");

    // Règle 7 — horloge et aléatoire injectés : ni now() ni randomUUID() hors des adaptateurs communs.
    @ArchTest
    static final ArchRule tempsEtAleatoireInjectes = noClasses().that()
            .resideOutsideOfPackage(RACINE + ".commun.infrastructure..")
            .should().callMethodWhere(lectureDirecteDuTempsOuDuHasard())
            .orShould().callConstructor(Random.class);

    // Règle 8 — aucun cycle, entre paquets ni entre modules.
    @ArchTest
    static final ArchRule aucunCycle = slices().matching(RACINE + ".(**)").should().beFreeOfCycles();

    @ArchTest
    static final ArchRule aucunCycleEntreModules = slices().matching(RACINE + ".(*)..").should().beFreeOfCycles();

    // Règle 9 — chaque méthode d'un port de données reçoit le tenant (ou un agrégat, qui le porte).
    @ArchTest
    static final ArchRule portsDeDonneesCantonnesAuLocataire = methods().that(methodeDePortDeDonnees())
            .should(new ArchCondition<>("recevoir un LocataireId ou un agrégat") {
                @Override
                public void check(JavaMethod methode, ConditionEvents evenements) {
                    boolean cantonnee = methode.getRawParameterTypes().stream().anyMatch(type ->
                            type.isEquivalentTo(LocataireId.class) || type.getPackageName().endsWith(".domaine.entite")
                                    || IDENTIFIANTS_EDITEUR.stream().anyMatch(type::isEquivalentTo));
                    if (!cantonnee) {
                        evenements.add(SimpleConditionEvent.violated(methode, methode.getFullName()
                                + " ne reçoit ni LocataireId ni agrégat"));
                    }
                }
            });

    // Règle 10 — pas d'identifiant primitif dans la signature d'un port (objets valeur).
    @ArchTest
    static final ArchRule portsSansUuidBrut = methods().that().areDeclaredInClassesThat().resideInAPackage("..port..")
            .and().areDeclaredInClassesThat().areInterfaces()
            .and().areDeclaredInClassesThat().doNotHaveSimpleName("GenerateurIdentifiant")
            .should().notHaveRawReturnType(UUID.class)
            .andShould(new ArchCondition<>("ne recevoir aucun UUID brut") {
                @Override
                public void check(JavaMethod methode, ConditionEvents evenements) {
                    if (methode.getRawParameterTypes().stream().anyMatch(type -> type.isEquivalentTo(UUID.class))) {
                        evenements.add(SimpleConditionEvent.violated(methode, methode.getFullName() + " reçoit un UUID"));
                    }
                }
            });

    // ADR 0011 — l'exception « registre plateforme » (port couvrant tous les tenants) n'existe que dans le module locataire.
    @ArchTest
    static final ArchRule registrePlateformeReserveAuModuleLocataire = classes()
            .that().areAnnotatedWith(RegistrePlateforme.class)
            .should().resideInAPackage(RACINE + ".locataire..")
            .because("seule la console plateforme lit le registre de tous les tenants (ADR 0011)");

    // ADR 0020 — les identifiants des données de l'éditeur (catalogue commercial) ne circulent que dans le module locataire.
    @ArchTest
    static final ArchRule identifiantsEditeurReservesAuModuleLocataire = noClasses()
            .that().resideOutsideOfPackage(RACINE + ".locataire..")
            .should().dependOnClassesThat(DescribedPredicate.describe("identifiant de l'éditeur",
                    classe -> IDENTIFIANTS_EDITEUR.stream().anyMatch(classe::isEquivalentTo)))
            .because("seule la console plateforme manipule le catalogue commercial (ADR 0020)");

    // ADR 0011 — la portée plateforme (visibilité de tout le registre) n'est posée que par le module locataire.
    @ArchTest
    static final ArchRule porteePlateformeReserveeAuModuleLocataire = noClasses()
            .that().resideOutsideOfPackages(RACINE + ".locataire..", RACINE + ".commun.infrastructure.locataire..")
            .should().dependOnClassesThat().haveSimpleName("PorteePlateforme")
            .because("la portée plateforme ne doit jamais servir à lire les données d'un tenant (ADR 0011)");

    // Pagination côté serveur : une lecture rend une Page ou un Optional, jamais une collection brute (sauf référentiel borné).
    @ArchTest
    static final ArchRule lecturesPaginees = methods().that(lectureExposee())
            .should(new ArchCondition<>("retourner Page ou Optional (sauf @ReferentielBorne ou @LectureComposeeBornee, ADR 0050)") {
                @Override
                public void check(JavaMethod methode, ConditionEvents evenements) {
                    JavaClass retour = methode.getRawReturnType();
                    boolean bornee = retour.isEquivalentTo(Page.class) || retour.isEquivalentTo(Optional.class)
                            || methode.isAnnotatedWith(ReferentielBorne.class)
                            || methode.isAnnotatedWith(LectureComposeeBornee.class);
                    if (!bornee) {
                        evenements.add(SimpleConditionEvent.violated(methode, methode.getFullName()
                                + " retourne une collection non bornée"));
                    }
                }
            });

    // Le décodeur de jetons à secret partagé n'existe qu'en développement local et en test.
    @ArchTest
    static final ArchRule secretPartageEnDeveloppementSeulement = classes()
            .that().resideInAPackage("..infrastructure.config..")
            .and(DescribedPredicate.describe("dépendent de SecretKeySpec", classe -> classe.getDirectDependenciesFromSelf()
                    .stream().anyMatch(dependance -> dependance.getTargetClass().getName()
                            .equals("javax.crypto.spec.SecretKeySpec"))))
            .should(new ArchCondition<>("être limitées aux profils local et test") {
                @Override
                public void check(JavaClass classe, ConditionEvents evenements) {
                    boolean limitee = classe.tryGetAnnotationOfType(Profile.class)
                            .map(profil -> Set.of("local", "test").containsAll(Arrays.asList(profil.value())))
                            .orElse(false);
                    if (!limitee) {
                        evenements.add(SimpleConditionEvent.violated(classe, classe.getName()
                                + " n'est pas limitée aux profils local et test"));
                    }
                }
            });

    // La connexion de démonstration (ADR 0018) et tout émetteur de jetons n'existent qu'en développement local et en test, sauf
    // l'unique émetteur des sessions par compte local (ADR 0039), nommé ici et contraint par la règle suivante.
    @ArchTest
    static final ArchRule connexionDeDemonstrationEnDeveloppementSeulement = classes()
            .that(DescribedPredicate.describe("composent la connexion de démonstration ou émettent des jetons", classe ->
                    (classe.getSimpleName().contains("Demonstration") && (classe.getPackageName().endsWith(".api.controller")
                            || classe.getPackageName().endsWith(".infrastructure.config")
                            || classe.getPackageName().endsWith(".infrastructure.securite")
                            || classe.getPackageName().endsWith(".adaptateur")))
                            || (dependDe(classe, JWT_ENCODER) && !classe.getName().equals(EMETTEUR_SESSION_LOCALE))))
            .should(new ArchCondition<>("être limitées aux profils local et test") {
                @Override
                public void check(JavaClass classe, ConditionEvents evenements) {
                    boolean limitee = classe.tryGetAnnotationOfType(Profile.class)
                            .map(profil -> Set.of("local", "test").containsAll(Arrays.asList(profil.value())))
                            .orElse(false);
                    if (!limitee) {
                        evenements.add(SimpleConditionEvent.violated(classe, classe.getName()
                                + " n'est pas limitée aux profils local et test"));
                    }
                }
            });

    // ADR 0039 — l'émetteur des sessions locales signe par clé asymétrique seulement : ni secret partagé, ni algorithme HMAC.
    @ArchTest
    static final ArchRule emetteurSessionLocaleAsymetrique = classes()
            .that().haveFullyQualifiedName(EMETTEUR_SESSION_LOCALE)
            .should(new ArchCondition<>("ne dépendre d'aucun secret partagé") {
                @Override
                public void check(JavaClass classe, ConditionEvents evenements) {
                    SECRETS_PARTAGES.stream().filter(secret -> dependDe(classe, secret)).forEach(secret -> evenements.add(
                            SimpleConditionEvent.violated(classe, classe.getName() + " dépend de " + secret)));
                }
            });

    private static boolean dependDe(JavaClass classe, String cible) {
        return classe.getDirectDependenciesFromSelf().stream().anyMatch(dependance -> dependance.getTargetClass().getName().equals(cible));
    }

    private static String module(JavaClass classe) {
        String reste = classe.getPackageName().substring(RACINE.length() + 1);
        int point = reste.indexOf('.');
        return point < 0 ? reste : reste.substring(0, point);
    }

    private static boolean violeIsolation(JavaClass source, JavaClass cible) {
        if (!cible.getPackageName().startsWith(RACINE + ".") || !source.getPackageName().startsWith(RACINE + ".")) {
            return false;
        }
        String depuis = module(source);
        String vers = module(cible);
        if (vers.equals(depuis) || vers.equals(COMMUN)) {
            return false;
        }
        boolean publie = PAQUETS_PUBLIES.stream().anyMatch(cible.getPackageName()::endsWith);
        return depuis.equals(COMMUN) || !publie;
    }

    private static DescribedPredicate<JavaMethodCall> lectureDirecteDuTempsOuDuHasard() {
        return DescribedPredicate.describe("now() ou UUID.randomUUID()", appel ->
                (appel.getName().equals("now") && HORLOGES.contains(appel.getTargetOwner().getName()))
                        || (appel.getName().equals("randomUUID") && appel.getTargetOwner().isEquivalentTo(UUID.class)));
    }

    private static DescribedPredicate<JavaMethod> methodeDePortDeDonnees() {
        return DescribedPredicate.describe("méthodes des ports …Repository et …Lecture", methode -> {
            JavaClass port = methode.getOwner();
            boolean paquetDePort = port.getPackageName().endsWith(".domaine.port")
                    || port.getPackageName().endsWith(".application.port");
            // Exception explicite et contrôlée par les règles ci-dessus : le registre plateforme (ADR 0011).
            return paquetDePort && port.isInterface() && !port.isAnnotatedWith(RegistrePlateforme.class)
                    && (port.getSimpleName().endsWith("Repository") || port.getSimpleName().endsWith("Lecture"));
        });
    }

    private static DescribedPredicate<JavaMethod> lectureExposee() {
        return DescribedPredicate.describe("méthodes publiques des gestionnaires de requête et des ports de lecture",
                methode -> {
                    JavaClass proprietaire = methode.getOwner();
                    boolean gestionnaire = proprietaire.getPackageName().endsWith(".application.requete.gestionnaire")
                            && methode.getModifiers().contains(JavaModifier.PUBLIC);
                    boolean portDeLecture = proprietaire.getPackageName().endsWith(".application.port")
                            && proprietaire.isInterface() && proprietaire.getSimpleName().endsWith("Lecture");
                    return gestionnaire || portDeLecture;
                });
    }
}
