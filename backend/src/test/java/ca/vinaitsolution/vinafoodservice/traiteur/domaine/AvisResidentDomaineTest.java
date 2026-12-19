package ca.vinaitsolution.vinafoodservice.traiteur.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.entite.DemandeTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.evenement.EtatDemandeTraiteurChange;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.exception.TransitionInvalide;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.CourrielAvis;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.EtatDemandeTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.Etape;
import ca.vinaitsolution.vinafoodservice.traiteur.doublure.TraiteurFabrique;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static ca.vinaitsolution.vinafoodservice.traiteur.doublure.TraiteurFabrique.CHEF;
import static ca.vinaitsolution.vinafoodservice.traiteur.doublure.TraiteurFabrique.MAINTENANT;
import static ca.vinaitsolution.vinafoodservice.traiteur.doublure.TraiteurFabrique.texte;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Avis au résident par courriel consenti (VF-43, ADR 0171) : adresse, consentement, changements d'état publiés, effacement. */
class AvisResidentDomaineTest {

    private static final Instant PLUS_TARD = MAINTENANT.plusSeconds(3600);
    private static final CourrielAvis ADRESSE = new CourrielAvis("resident@exemple.ca");

    @Test
    void doitRetenirUneAdresseConsentieSurUnCanalActifSansSesEspacesDeBord() {
        // Act
        Optional<CourrielAvis> avis = CourrielAvis.consentie("  resident@exemple.ca ", true, true);

        // Assert
        assertThat(avis).contains(ADRESSE);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void doitNeRienRetenirSansAdresseQuelsQueSoientLeCanalEtLeConsentement(String saisie) {
        // Act
        List<Optional<CourrielAvis>> retenues = List.of(CourrielAvis.consentie(saisie, true, false),
                CourrielAvis.consentie(saisie, false, true));

        // Assert
        assertThat(retenues).containsOnly(Optional.empty());
    }

    @ParameterizedTest
    @CsvSource({
        "false, true, courrielAvis, traiteur.avis.canal-inactif",
        "false, false, courrielAvis, traiteur.avis.canal-inactif",
        "true, false, consentementAvis, traiteur.avis.consentement-requis"})
    void doitRefuserUneAdresseSansCanalActifOuSansConsentement(boolean canalActif, boolean consentement, String champ, String code) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> CourrielAvis.consentie("resident@exemple.ca", consentement, canalActif))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp(champ, code));
    }

    @ParameterizedTest
    @ValueSource(strings = {"sans-arobase.exemple.ca", "a b@exemple.ca", "resident@exemple", "resident@exemple.ca\nBcc: x@y.ca",
        "<resident@exemple.ca>", "resident@exemple.c"})
    void doitRefuserUneAdresseDeFormeInvalide(String saisie) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> CourrielAvis.consentie(saisie, true, true))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("courrielAvis", "traiteur.avis.courriel-invalide"));
    }

    @Test
    void doitBornerLAdresseADeuxCentCinquanteQuatreCaracteres() {
        // Arrange
        String domaine = "d".repeat(63) + "." + "e".repeat(63) + "." + "f".repeat(63) + ".ca";
        String borne = "r".repeat(CourrielAvis.MAXIMUM - domaine.length() - 1) + "@" + domaine;

        // Act
        CourrielAvis adresse = new CourrielAvis(borne);

        // Assert
        assertThat(adresse.valeur()).hasSize(CourrielAvis.MAXIMUM);
    }

    @Test
    void doitRefuserUneAdresseDeDeuxCentCinquanteCinqCaracteres() {
        // Arrange
        String domaine = "d".repeat(63) + "." + "e".repeat(63) + "." + "f".repeat(63) + ".ca";
        String tropLongue = "r".repeat(CourrielAvis.MAXIMUM - domaine.length()) + "@" + domaine;

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new CourrielAvis(tropLongue));
    }

    @Test
    void doitRefuserUneAdresseAbsente() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new CourrielAvis(null));
    }

    @ParameterizedTest
    @CsvSource({"SOUMISE, false, false", "PRECISION_DEMANDEE, false, true", "ACCEPTEE, false, true", "REFUSEE, true, true",
        "SERVIE, true, true", "ANNULEE, true, false"})
    void doitDireQuelsEtatsSontFinauxEtAvises(EtatDemandeTraiteur etat, boolean finale, boolean avisee) {
        // Act
        List<Boolean> qualites = List.of(etat.estFinale(), etat.estAvisee());

        // Assert
        assertThat(qualites).containsExactly(finale, avisee);
    }

    @Test
    void doitPublierLeChangementDUnGesteDuChefAvecLAdresseConsentie() {
        // Arrange
        DemandeTraiteur demande = avecAdresse();

        // Act
        demande.demanderPrecision(texte("Combien de végétariens ?"), CHEF, MAINTENANT);

        // Assert
        assertThat(demande.changements()).containsExactly(new EtatDemandeTraiteurChange(demande.identite().locataire(),
                demande.identite().id().valeur(), "PRECISION_DEMANDEE", Optional.of("resident@exemple.ca")));
        assertThat(demande.avis()).contains(ADRESSE);
    }

    @Test
    void doitPublierLeChangementSansAdresseQuandLeResidentNEnAPasDonne() {
        // Arrange
        DemandeTraiteur demande = TraiteurFabrique.demande();

        // Act
        demande.accepter(TraiteurFabrique.acceptation(), CHEF, MAINTENANT, Optional.empty());

        // Assert
        assertThat(demande.changements()).singleElement().satisfies(change -> {
            assertThat(change.etat()).isEqualTo("ACCEPTEE");
            assertThat(change.courriel()).isEmpty();
        });
    }

    @Test
    void doitAviserPuisEffacerLAdresseAuRefus() {
        // Arrange
        DemandeTraiteur demande = avecAdresse();

        // Act
        demande.refuser(texte("Cuisine fermée"), CHEF, MAINTENANT);

        // Assert
        assertThat(demande.changements()).extracting(EtatDemandeTraiteurChange::courriel).containsExactly(Optional.of(
                "resident@exemple.ca"));
        assertThat(demande.avis()).isEmpty();
    }

    @Test
    void doitAviserChaqueGesteDuChefJusquAuServiceQuiEffaceLAdresse() {
        // Arrange
        DemandeTraiteur demande = avecAdresse();
        demande.accepter(TraiteurFabrique.acceptation(), CHEF, MAINTENANT, Optional.empty());

        // Act
        demande.servir(CHEF, PLUS_TARD);

        // Assert
        assertThat(demande.changements()).extracting(EtatDemandeTraiteurChange::etat).containsExactly("ACCEPTEE", "SERVIE");
        assertThat(demande.changements()).extracting(EtatDemandeTraiteurChange::courriel).containsOnly(Optional.of(
                "resident@exemple.ca"));
        assertThat(demande.avis()).isEmpty();
    }

    @Test
    void doitTaireLesGestesDuResidentEtEffacerLAdresseALAnnulation() {
        // Arrange
        DemandeTraiteur demande = avecAdresse();
        demande.modifier(TraiteurFabrique.besoin(), MAINTENANT);

        // Act
        demande.annuler(PLUS_TARD);

        // Assert
        assertThat(demande.changements()).isEmpty();
        assertThat(demande.avis()).isEmpty();
    }

    @Test
    void doitTaireLeGesteDuChefQuandIlEstLuiMemeLeDemandeur() {
        // Arrange
        DemandeTraiteur demande = DemandeTraiteur.deposer(new DemandeTraiteur.Identite(TraiteurFabrique.demande().identite().id(),
                new LocataireId(UUID.randomUUID()), TraiteurFabrique.demande().identite().site(), CHEF), TraiteurFabrique.besoin(),
                MAINTENANT);

        // Act
        demande.refuser(texte("Erreur de saisie"), CHEF, PLUS_TARD);

        // Assert
        assertThat(demande.changements()).isEmpty();
    }

    @Test
    void doitRemplacerPuisRetirerLAdresseTantQueLaDemandeNEstPasFinale() {
        // Arrange
        DemandeTraiteur demande = avecAdresse();
        demande.accepter(TraiteurFabrique.acceptation(), CHEF, MAINTENANT, Optional.empty());
        CourrielAvis autre = new CourrielAvis("autre@exemple.ca");
        demande.definirAvis(Optional.of(autre));
        assertThat(demande.avis()).contains(autre);

        // Act
        demande.definirAvis(Optional.empty());

        // Assert
        assertThat(demande.avis()).isEmpty();
        assertThat(demande.etapes()).hasSize(2);
    }

    @Test
    void doitRefuserDeDefinirLAdresseDUneDemandeFinale() {
        // Arrange
        DemandeTraiteur demande = avecAdresse();
        demande.annuler(MAINTENANT);
        Optional<CourrielAvis> adresse = Optional.of(ADRESSE);

        // Act & Assert
        assertThatExceptionOfType(TransitionInvalide.class).isThrownBy(() -> demande.definirAvis(adresse));
    }

    @Test
    void doitRefuserUneDemandeFinaleChargeeAvecUneAdresse() {
        // Arrange
        List<Etape> journal = List.of(new Etape(EtatDemandeTraiteur.REFUSEE, CHEF, MAINTENANT, Optional.of(texte("Complet"))));
        Optional<CourrielAvis> adresse = Optional.of(ADRESSE);

        // Act & Assert
        assertThatExceptionOfType(IllegalArgumentException.class).isThrownBy(() -> new DemandeTraiteur.Etat(EtatDemandeTraiteur.REFUSEE,
                Optional.empty(), adresse, journal, VersionAgregat.INITIALE));
    }

    @Test
    void doitRechargerLAdresseDUneDemandeEnCoursSansChangementAPublier() {
        // Arrange
        DemandeTraiteur deposee = avecAdresse();

        // Act
        DemandeTraiteur chargee = new DemandeTraiteur(deposee.identite(), deposee.besoin(), new DemandeTraiteur.Etat(deposee.etat(),
                deposee.acceptation(), deposee.avis(), deposee.etapes(), new VersionAgregat(2)));

        // Assert
        assertThat(chargee.avis()).contains(ADRESSE);
        assertThat(chargee.changements()).isEmpty();
    }

    @Test
    void doitExigerUnEvenementComplet() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        UUID demande = UUID.randomUUID();
        List<Runnable> constructions = List.of(
                () -> new EtatDemandeTraiteurChange(null, demande, "SERVIE", Optional.empty()),
                () -> new EtatDemandeTraiteurChange(locataire, null, "SERVIE", Optional.empty()),
                () -> new EtatDemandeTraiteurChange(locataire, demande, null, Optional.empty()),
                () -> new EtatDemandeTraiteurChange(locataire, demande, "SERVIE", null));

        // Act
        long refus = constructions.stream().filter(AvisResidentDomaineTest::echoueSurNul).count();

        // Assert
        assertThat(refus).isEqualTo(4);
    }

    private static DemandeTraiteur avecAdresse() {
        DemandeTraiteur demande = TraiteurFabrique.demande();
        demande.definirAvis(Optional.of(ADRESSE));
        return demande;
    }

    private static boolean echoueSurNul(Runnable construction) {
        try {
            construction.run();
            return false;
        } catch (NullPointerException attendue) {
            return true;
        }
    }
}
