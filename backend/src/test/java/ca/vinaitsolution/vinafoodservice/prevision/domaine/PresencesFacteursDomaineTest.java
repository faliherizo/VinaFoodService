package ca.vinaitsolution.vinafoodservice.prevision.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.FacteurPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.ParametresPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.PresenceReelle;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.exception.FacteurIntrouvable;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.exception.PlafondFacteursAtteint;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.exception.SiteIntrouvable;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.CodeStrategie;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.DescriptionFacteur;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.EffetPourcentage;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.FenetreHistorique;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.Intervalle;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.MinimumObservations;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.NatureFacteur;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.NombrePresences;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.PeriodeFacteur;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.PermissionPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SourceFacteur;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.TypeRepasId;
import ca.vinaitsolution.vinafoodservice.prevision.doublure.PrevisionFabrique;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.catchThrowable;

/** Présences réelles, facteurs et paramètres de prévision (VF-16, CA-1, CA-3, CA-10). */
class PresencesFacteursDomaineTest {

    private static final Instant MAINTENANT = Instant.parse("2026-11-10T15:00:00Z");

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final SiteId camp = PrevisionFabrique.site();

    @ParameterizedTest
    @ValueSource(ints = {0, 100_000})
    void doitAccepterUnNombreDePresencesBorne(int nombre) {
        // Act
        NombrePresences presences = new NombrePresences(nombre);

        // Assert
        assertThat(presences.valeur()).isEqualTo(nombre);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(ints = {-1, 100_001})
    void doitRefuserUnNombreDePresencesHorsBornes(Integer nombre) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new NombrePresences(nombre))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("nombre", "prevision.presence.nombre-invalide"));
    }

    @Test
    void doitCorrigerUnePresenceEnConservantSonIdentifiantEtSonRepas() {
        // Arrange
        PresenceReelle presence = PrevisionFabrique.presence(locataire, repas("2026-11-09"), 40);
        PresenceReelle.Saisie nouvelle = new PresenceReelle.Saisie(PrevisionFabrique.AUTEUR, MAINTENANT);

        // Act
        PresenceReelle corrigee = presence.corrigee(new NombrePresences(42), nouvelle);

        // Assert
        assertThat(corrigee).isEqualTo(new PresenceReelle(presence.id(), locataire, presence.repas(), new NombrePresences(42),
                nouvelle));
    }

    @ParameterizedTest
    @CsvSource({"-100", "200"})
    void doitAccepterUnEffetBorne(int effet) {
        // Act
        EffetPourcentage pourcentage = new EffetPourcentage(effet);

        // Assert
        assertThat(pourcentage.valeur()).isEqualTo(effet);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(ints = {-101, 201})
    void doitRefuserUnEffetHorsBornes(Integer effet) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new EffetPourcentage(effet))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("effetPourcentage", "prevision.facteur.effet-invalide"));
    }

    @Test
    void doitRetirerLesEspacesDeLaDescription() {
        // Act
        DescriptionFacteur description = new DescriptionFacteur("  Arrêt de l'usine  ");

        // Assert
        assertThat(description.valeur()).isEqualTo("Arrêt de l'usine");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {" a ", "201"})
    void doitRefuserUneDescriptionTropCourteOuTropLongue(String description) {
        // Arrange
        String saisie = "201".equals(description) ? "x".repeat(201) : description;

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new DescriptionFacteur(saisie))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("description", "prevision.facteur.description-invalide"));
    }

    @Test
    void doitReconnaitreChaqueNatureEtSaSource() {
        // Act
        NatureFacteur travaux = NatureFacteur.depuis("TRAVAUX");

        // Assert
        assertThat(travaux.source()).isEqualTo(SourceFacteur.TRAVAUX);
        assertThat(NatureFacteur.depuis("EVENEMENT").source()).isEqualTo(SourceFacteur.EVENEMENT);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"METEO", "travaux"})
    void doitRefuserUneNatureInconnue(String nature) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> NatureFacteur.depuis(nature))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("nature", "prevision.facteur.nature-inconnue"));
    }

    @Test
    void doitCouvrirChaqueJourDeLaPeriodeBornesComprises() {
        // Arrange
        PeriodeFacteur periode = new PeriodeFacteur(LocalDate.parse("2026-11-10"), LocalDate.parse("2026-11-12"));

        // Act
        boolean[] couverts = {periode.couvre(LocalDate.parse("2026-11-09")), periode.couvre(LocalDate.parse("2026-11-10")),
            periode.couvre(LocalDate.parse("2026-11-12")), periode.couvre(LocalDate.parse("2026-11-13"))};

        // Assert
        assertThat(couverts).containsExactly(false, true, true, false);
    }

    @Test
    void doitAccepterUnePeriodeDUnJourEtUneDe366Jours() {
        // Act
        PeriodeFacteur longue = new PeriodeFacteur(LocalDate.parse("2026-01-01"), LocalDate.parse("2027-01-01"));

        // Assert
        assertThat(longue.au()).isEqualTo(LocalDate.parse("2027-01-01"));
        assertThat(new PeriodeFacteur(LocalDate.parse("2026-01-01"), LocalDate.parse("2026-01-01")).du())
                .isEqualTo(LocalDate.parse("2026-01-01"));
    }

    @ParameterizedTest
    @CsvSource({"2026-01-02, 2026-01-01", "2026-01-01, 2027-01-02"})
    void doitRefuserUnePeriodeInverseeOuDePlusDe366Jours(LocalDate du, LocalDate au) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new PeriodeFacteur(du, au))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("au", "prevision.facteur.periode-invalide"));
    }

    @Test
    void doitDireSiUnFacteurCouvreUnJourDeSonSite() {
        // Arrange
        FacteurPrevision facteur = PrevisionFabrique.facteur(locataire, camp, NatureFacteur.TRAVAUX,
                new PrevisionFabrique.Periode("2026-11-10", "2026-11-12", -30));

        // Act
        boolean couvert = facteur.couvre(LocalDate.parse("2026-11-11"));

        // Assert
        assertThat(couvert).isTrue();
        assertThat(facteur.site()).isEqualTo(camp);
    }

    @ParameterizedTest
    @CsvSource({"contingents, CONTINGENTS", "correction-ecarts, CORRECTION_ECARTS"})
    void doitReconnaitreLesStrategiesParLeurCode(String code, CodeStrategie attendue) {
        // Act
        CodeStrategie strategie = CodeStrategie.depuis(code);

        // Assert
        assertThat(strategie).isEqualTo(attendue);
        assertThat(strategie.code()).isEqualTo(code);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"CONTINGENTS", "apprentissage"})
    void doitRefuserUneStrategieInconnue(String code) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> CodeStrategie.depuis(code))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("strategie", "prevision.parametres.strategie-inconnue"));
    }

    @ParameterizedTest
    @CsvSource({"6, fenetreJours, prevision.parametres.fenetre-invalide", "91, fenetreJours, prevision.parametres.fenetre-invalide",
        ", fenetreJours, prevision.parametres.fenetre-invalide"})
    void doitBornerLaFenetreHistorique(Integer jours, String champ, String code) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new FenetreHistorique(jours))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp(champ, code));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(ints = {0, 61})
    void doitBornerLeMinimumDObservations(Integer minimum) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new MinimumObservations(minimum))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("minimumObservations", "prevision.parametres.minimum-invalide"));
    }

    @Test
    void doitRefuserUnMinimumDObservationsSuperieurALaFenetre() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new ParametresPrevision.Reglage(
                CodeStrategie.CORRECTION_ECARTS, new FenetreHistorique(7), new MinimumObservations(8)))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("minimumObservations", "prevision.parametres.minimum-superieur-fenetre"));
    }

    @Test
    void doitProposerLaCorrectionDesEcartsSur28JoursEtCinqObservationsParDefaut() {
        // Act
        ParametresPrevision parametres = ParametresPrevision.parDefaut(locataire);

        // Assert
        assertThat(parametres.locataire()).isEqualTo(locataire);
        assertThat(parametres.reglage()).isEqualTo(new ParametresPrevision.Reglage(CodeStrategie.CORRECTION_ECARTS,
                new FenetreHistorique(28), new MinimumObservations(5)));
        assertThat(parametres.revision().version()).isEqualTo(VersionAgregat.INITIALE);
        assertThat(parametres.revision().auteur()).isEmpty();
    }

    @Test
    void doitRemplacerLeReglageSurLaVersionLueEtAvancerLaVersion() {
        // Arrange
        ParametresPrevision parametres = ParametresPrevision.parDefaut(locataire);
        ParametresPrevision.Reglage contingents = new ParametresPrevision.Reglage(CodeStrategie.CONTINGENTS,
                new FenetreHistorique(14), new MinimumObservations(3));

        // Act
        parametres.remplacer(contingents, new Modification(VersionAgregat.INITIALE, PrevisionFabrique.AUTEUR, MAINTENANT));

        // Assert
        assertThat(parametres.reglage()).isEqualTo(contingents);
        assertThat(parametres.revision().version()).isEqualTo(new VersionAgregat(1));
        assertThat(parametres.revision().auteur()).contains(PrevisionFabrique.AUTEUR);
    }

    @Test
    void doitRefuserUnRemplacementPrepareSurUneVersionDepasseeSansRienChanger() {
        // Arrange
        ParametresPrevision parametres = ParametresPrevision.parDefaut(locataire);
        ParametresPrevision.Reglage avant = parametres.reglage();

        // Act
        Throwable refus = catchThrowable(() -> parametres.remplacer(avant,
                new Modification(new VersionAgregat(3), PrevisionFabrique.AUTEUR, MAINTENANT)));

        // Assert
        assertThat(refus).isInstanceOf(ModificationConcurrente.class);
        assertThat(parametres.revision().version()).isEqualTo(VersionAgregat.INITIALE);
    }

    @ParameterizedTest
    @CsvSource({"-1, 3", "5, 4"})
    void doitRefuserUnIntervalleIncoherent(int minimum, int maximum) {
        // Act
        Throwable refus = catchThrowable(() -> new Intervalle(minimum, maximum));

        // Assert
        assertThat(refus).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void doitNommerLesNouvellesPermissionsEtLesRefusDeLaPrevision() {
        // Act
        String saisir = PermissionPrevision.SAISIR_PRESENCES.code();

        // Assert
        assertThat(saisir).isEqualTo("prevision.presences.saisir");
        assertThat(PermissionPrevision.PARAMETRER.code()).isEqualTo("prevision.parametrer");
        assertThat(new FacteurIntrouvable().code()).isEqualTo("prevision.facteur.introuvable");
        assertThat(new SiteIntrouvable().code()).isEqualTo("prevision.site.introuvable");
        assertThat(new PlafondFacteursAtteint().code()).isEqualTo("prevision.facteur.plafond-atteint");
    }

    private PresenceReelle.Repas repas(String jour) {
        return new PresenceReelle.Repas(camp, LocalDate.parse(jour), new TypeRepasId(UUID.randomUUID()));
    }
}
