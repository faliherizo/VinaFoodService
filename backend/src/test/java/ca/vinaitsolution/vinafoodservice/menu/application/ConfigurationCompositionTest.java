package ca.vinaitsolution.vinafoodservice.menu.application;

import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.ClasserMetsCommande;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.DefinirRegleCommande;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire.ClasserMetsGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire.DefinirRegleGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.port.ReferencesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.validator.RegleValidation;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.RegleEnregistreeVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.RegleVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.VersionEnregistreeVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.ParametrageHorsPortee;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.MetsIntrouvable;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.PlafondReglesAtteint;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.RegleIntrouvable;
import ca.vinaitsolution.vinafoodservice.menu.domaine.service.RegistreStrategies;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CodeStrategie;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.FamilleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RegleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Severite;
import ca.vinaitsolution.vinafoodservice.menu.doublure.BottinMenuFixe;
import ca.vinaitsolution.vinafoodservice.menu.doublure.ClassementMetsRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.menu.doublure.CompositionFabrique;
import ca.vinaitsolution.vinafoodservice.menu.doublure.RegleCompositionRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Règles de composition et familles des mets, configurées sur tout le tenant (VF-08, CA-3, CA-5 ; ADR 0119). */
class ConfigurationCompositionTest {

    private static final PorteeUtilisateur TOUT_LE_TENANT = permission -> Optional.empty();
    private static final PorteeUtilisateur UN_SITE = permission -> Optional.of(Set.of(UUID.randomUUID()));
    private static final UUID NOUVELLE = UUID.randomUUID();

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final HorlogeReglable horloge = new HorlogeReglable(CompositionFabrique.MAINTENANT);
    private final BottinMenuFixe bottin = new BottinMenuFixe();
    private final UUID volaille = bottin.reference(ReferencesMenu.Usage.FAMILLES, "VOLAILLE", true);
    private final UUID boeuf = bottin.reference(ReferencesMenu.Usage.FAMILLES, "BOEUF", true);
    private final UUID retiree = bottin.reference(ReferencesMenu.Usage.FAMILLES, "ANCIENNE", false);
    private final UUID diner = bottin.reference(ReferencesMenu.Usage.TYPES_REPAS, "DINER", true);
    private final UUID soupe = bottin.reference(ReferencesMenu.Usage.TYPES_PLAT, "SOUPE", true);
    private final RegistreStrategies registre = ApplicationComposition.registre();
    private final RegleCompositionRepositoryMemoire regles = new RegleCompositionRepositoryMemoire();
    private final ClassementMetsRepositoryMemoire classements = new ClassementMetsRepositoryMemoire();
    private final DefinirRegleGestionnaire definition = definition(TOUT_LE_TENANT);
    private final ClasserMetsGestionnaire classement = classement(TOUT_LE_TENANT);
    private final RecetteId pate = bottin.mets("Pâté chinois", null);

    @Test
    void doitCreerUneRegleActiveALaVersionZero() {
        // Act
        RegleEnregistreeVue creee = definition.traiter(regle(Optional.empty(), saisie("non-redondance", familles(Set.of(volaille)))));

        // Assert
        assertThat(creee).isEqualTo(new RegleEnregistreeVue(NOUVELLE, 0));
        assertThat(regles.regles(locataire)).singleElement().extracting(RegleVue::strategie, RegleVue::severite, RegleVue::estActive)
                .containsExactly("non-redondance", Severite.BLOQUANTE, true);
    }

    @Test
    void doitRestreindreUneRegleAUnTypeDeSiteEnVigueur() {
        // Arrange
        UUID camp = bottin.reference(ReferencesMenu.Usage.TYPES_SITE, "CAMP", true);
        DefinirRegleCommande.Saisie saisie = new DefinirRegleCommande.Saisie("non-redondance", familles(Set.of(volaille)), "BLOQUANTE", true,
                Optional.of(camp));

        // Act
        definition.traiter(regle(Optional.empty(), saisie));

        // Assert
        assertThat(regles.regles(locataire)).singleElement().extracting(RegleVue::typeSiteId).isEqualTo(Optional.of(camp));
    }

    @Test
    void doitIgnorerLesParametresQueLaStrategieNAdmetPas() {
        // Arrange
        DefinirRegleCommande.Parametres saisis = new DefinirRegleCommande.Parametres(Set.of(volaille), List.of(), Optional.of(5), Set.of(),
                Set.of(soupe));

        // Act
        definition.traiter(regle(Optional.empty(), saisie("non-redondance", saisis)));

        // Assert
        assertThat(regles.regles(locataire)).singleElement().extracting(vue -> vue.parametres().seuil(), vue -> vue.parametres().typesPlat())
                .containsExactly(Optional.empty(), Set.of());
    }

    @Test
    void doitModifierUneRegleSurLaVersionLue() {
        // Arrange
        definition.traiter(regle(Optional.empty(), saisie("repetition", seuil(3))));
        DefinirRegleCommande modification = new DefinirRegleCommande(locataire, Optional.of(new RegleId(NOUVELLE)),
                new DefinirRegleCommande.Saisie("repetition", seuil(7), "AVERTISSEMENT", false), VersionAgregat.INITIALE,
                CompositionFabrique.CHEF);

        // Act
        RegleEnregistreeVue modifiee = definition.traiter(modification);

        // Assert
        assertThat(modifiee).isEqualTo(new RegleEnregistreeVue(NOUVELLE, 1));
        assertThat(regles.regles(locataire)).singleElement().extracting(vue -> vue.parametres().seuil(), RegleVue::estActive)
                .containsExactly(Optional.of(7), false);
    }

    @Test
    void doitRefuserUneModificationSurUneVersionDepassee() {
        // Arrange
        definition.traiter(regle(Optional.empty(), saisie("repetition", seuil(3))));
        DefinirRegleCommande perimee = new DefinirRegleCommande(locataire, Optional.of(new RegleId(NOUVELLE)), saisie("repetition", seuil(4)),
                new VersionAgregat(5), CompositionFabrique.CHEF);

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> definition.traiter(perimee));
    }

    @Test
    void doitRefuserDeModifierUneRegleInconnue() {
        // Arrange
        DefinirRegleCommande commande = regle(Optional.of(new RegleId(UUID.randomUUID())), saisie("repetition", seuil(3)));

        // Act & Assert
        assertThatExceptionOfType(RegleIntrouvable.class).isThrownBy(() -> definition.traiter(commande));
    }

    @Test
    void doitRefuserUneTrenteEtUniemeRegle() {
        // Arrange
        IntStream.range(0, 30).forEach(rang -> regles.ajouter(ApplicationComposition.regle(locataire, "repetition",
                CompositionFabrique.seuil(Optional.of(3)), Severite.AVERTISSEMENT)));
        DefinirRegleCommande commande = regle(Optional.empty(), saisie("repetition", seuil(3)));

        // Act & Assert
        assertThatExceptionOfType(PlafondReglesAtteint.class).isThrownBy(() -> definition.traiter(commande));
    }

    @Test
    void doitReserverLaConfigurationAQuiGereTousLesSites() {
        // Arrange
        DefinirRegleGestionnaire limitee = definition(UN_SITE);
        DefinirRegleCommande commande = regle(Optional.empty(), saisie("repetition", seuil(3)));

        // Act & Assert
        assertThatExceptionOfType(ParametrageHorsPortee.class).isThrownBy(() -> limitee.traiter(commande));
    }

    @Test
    void doitRapporterEnsembleLaStrategieInconnueLaSeveriteEtLaFamilleRetiree() {
        // Arrange
        DefinirRegleCommande commande = regle(Optional.empty(), new DefinirRegleCommande.Saisie("inventee", familles(Set.of(retiree)),
                "CRITIQUE", true));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> definition.traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("strategie", CodeStrategie.INCONNUE), new ErreurChamp("severite", RegleValidation.SEVERITE_INVALIDE),
                        new ErreurChamp("parametres.familles", RegleValidation.REFERENCE_INCONNUE));
    }

    @Test
    void doitRefuserUnCodeDeStrategieMalForme() {
        // Arrange
        DefinirRegleCommande commande = regle(Optional.empty(), saisie(" ", seuil(3)));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> definition.traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("strategie", CodeStrategie.INCONNUE));
    }

    @Test
    void doitNommerLeSeuilHorsBornes() {
        // Arrange
        DefinirRegleCommande commande = regle(Optional.empty(), saisie("repetition", seuil(500)));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> definition.traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("parametres.seuil", RegistreStrategies.SEUIL_INVALIDE));
    }

    @Test
    void doitNommerLeParametreExigeEtLesReferencesInconnuesDesAccordsEtDesTypes() {
        // Arrange
        DefinirRegleCommande.Parametres saisis = new DefinirRegleCommande.Parametres(Set.of(), List.of(
                new DefinirRegleCommande.AccordSaisi(volaille, UUID.randomUUID())), Optional.empty(), Set.of(UUID.randomUUID()), Set.of());
        DefinirRegleCommande commande = regle(Optional.empty(), saisie("harmonie", saisis));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> definition.traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("parametres.accords", RegleValidation.REFERENCE_INCONNUE),
                        new ErreurChamp("parametres.typesRepas", RegleValidation.REFERENCE_INCONNUE));
    }

    @Test
    void doitRefuserChaqueValeurAbsenteSurSonParametreSansErreurInterne() {
        // Arrange
        Set<UUID> familleAbsente = new HashSet<>(Arrays.asList(volaille, null));
        Set<UUID> referenceAbsente = new HashSet<>(Arrays.asList((UUID) null));
        DefinirRegleCommande.Parametres saisis = new DefinirRegleCommande.Parametres(familleAbsente,
                List.of(new DefinirRegleCommande.AccordSaisi(volaille, null)), Optional.empty(), referenceAbsente, referenceAbsente);
        DefinirRegleCommande commande = regle(Optional.empty(), saisie("harmonie", saisis));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> definition.traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactlyInAnyOrder(new ErreurChamp("parametres.familles", RegleValidation.REFERENCE_INCONNUE),
                        new ErreurChamp("parametres.accords", RegleValidation.REFERENCE_INCONNUE),
                        new ErreurChamp("parametres.typesRepas", RegleValidation.REFERENCE_INCONNUE),
                        new ErreurChamp("parametres.typesPlat", RegleValidation.REFERENCE_INCONNUE));
    }

    @Test
    void doitNommerLeTypeDePlatInconnu() {
        // Arrange
        DefinirRegleCommande commande = regle(Optional.empty(), saisie("couverture-types", new DefinirRegleCommande.Parametres(Set.of(), List.of(),
                Optional.empty(), Set.of(diner), Set.of(UUID.randomUUID()))));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> definition.traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("parametres.typesPlat", RegleValidation.REFERENCE_INCONNUE));
    }

    @Test
    void doitNommerLeTypeDePlatExigeEtManquant() {
        // Arrange
        DefinirRegleCommande sansType = regle(Optional.empty(), saisie("couverture-types", new DefinirRegleCommande.Parametres(Set.of(),
                List.of(), Optional.empty(), Set.of(diner), Set.of())));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> definition.traiter(sansType))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("parametres.typesPlat", RegistreStrategies.PARAMETRE_REQUIS));
    }

    @Test
    void doitClasserUnMetsJamaisClasse() {
        // Act
        VersionEnregistreeVue version = classement.traiter(classer(List.of(volaille, boeuf), VersionAgregat.INITIALE));

        // Assert
        assertThat(version).isEqualTo(new VersionEnregistreeVue(1));
        assertThat(classements.charger(locataire, pate)).get().extracting(classe -> classe.familles().familles())
                .isEqualTo(Set.of(new FamilleId(volaille), new FamilleId(boeuf)));
    }

    @Test
    void doitReclasserSurLaVersionLueEtRefuserUneVersionDepassee() {
        // Arrange
        classement.traiter(classer(List.of(volaille), VersionAgregat.INITIALE));
        ClasserMetsCommande perimee = classer(List.of(boeuf), VersionAgregat.INITIALE);

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> classement.traiter(perimee));
    }

    @Test
    void doitRefuserUneFamilleRetireeOuInconnue() {
        // Arrange
        ClasserMetsCommande commande = classer(List.of(volaille, retiree), VersionAgregat.INITIALE);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> classement.traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("familles", ClasserMetsGestionnaire.FAMILLE_INCONNUE));
    }

    @Test
    void doitRefuserUneFamilleAbsente() {
        // Arrange
        ClasserMetsCommande commande = classer(Arrays.asList(volaille, null), VersionAgregat.INITIALE);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> classement.traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("familles", ClasserMetsGestionnaire.FAMILLE_INCONNUE));
    }

    @Test
    void doitRefuserUneFamilleChoisieDeuxFois() {
        // Arrange
        ClasserMetsCommande commande = classer(List.of(volaille, boeuf, volaille), VersionAgregat.INITIALE);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> classement.traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("familles", ClasserMetsGestionnaire.FAMILLE_EN_DOUBLE));
    }

    @Test
    void doitRefuserPlusDeCinqFamilles() {
        // Arrange
        List<UUID> six = List.of(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID());
        ClasserMetsCommande commande = classer(six, VersionAgregat.INITIALE);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> classement.traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .extracting(ErreurChamp::code).containsExactly(ClasserMetsGestionnaire.FAMILLE_INCONNUE, "menu.mets.familles-trop-nombreuses");
    }

    @Test
    void doitRefuserDeClasserUnMetsSansVersionActive() {
        // Arrange
        ClasserMetsCommande commande = new ClasserMetsCommande(locataire, CompositionFabrique.recette(), List.of(volaille), VersionAgregat.INITIALE,
                CompositionFabrique.CHEF);

        // Act & Assert
        assertThatExceptionOfType(MetsIntrouvable.class).isThrownBy(() -> classement.traiter(commande));
    }

    @Test
    void doitReserverLeClassementAQuiGereTousLesSites() {
        // Arrange
        ClasserMetsGestionnaire limite = classement(UN_SITE);
        ClasserMetsCommande commande = classer(List.of(volaille), VersionAgregat.INITIALE);

        // Act & Assert
        assertThatExceptionOfType(ParametrageHorsPortee.class).isThrownBy(() -> limite.traiter(commande));
    }

    private DefinirRegleGestionnaire definition(PorteeUtilisateur portee) {
        return new DefinirRegleGestionnaire(regles, new RegleValidation(registre, bottin),
                new DefinirRegleGestionnaire.Services(() -> NOUVELLE, horloge, portee));
    }

    private ClasserMetsGestionnaire classement(PorteeUtilisateur portee) {
        return new ClasserMetsGestionnaire(classements, bottin, bottin, new ClasserMetsGestionnaire.Services(portee, horloge));
    }

    private DefinirRegleCommande regle(Optional<RegleId> regle, DefinirRegleCommande.Saisie saisie) {
        return new DefinirRegleCommande(locataire, regle, saisie, VersionAgregat.INITIALE, CompositionFabrique.CHEF);
    }

    private ClasserMetsCommande classer(List<UUID> familles, VersionAgregat versionLue) {
        return new ClasserMetsCommande(locataire, pate, familles, versionLue, CompositionFabrique.CHEF);
    }

    private static DefinirRegleCommande.Saisie saisie(String strategie, DefinirRegleCommande.Parametres parametres) {
        return new DefinirRegleCommande.Saisie(strategie, parametres, "BLOQUANTE", true);
    }

    private static DefinirRegleCommande.Parametres familles(Set<UUID> familles) {
        return new DefinirRegleCommande.Parametres(familles, List.of(), Optional.empty(), Set.of(), Set.of());
    }

    private static DefinirRegleCommande.Parametres seuil(int seuil) {
        return new DefinirRegleCommande.Parametres(Set.of(), List.of(), Optional.of(seuil), Set.of(), Set.of());
    }
}
