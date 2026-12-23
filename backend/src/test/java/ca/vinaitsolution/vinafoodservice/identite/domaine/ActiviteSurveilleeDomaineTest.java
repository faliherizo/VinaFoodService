package ca.vinaitsolution.vinafoodservice.identite.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.ActiviteAccesConsignee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.EvenementAcces;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SujetUtilisateur;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Activités du journal des accès surveillées par la détection d'accès anormaux (ADR 0196). */
class ActiviteSurveilleeDomaineTest {

    private static final LocataireId TENANT = new LocataireId(UUID.randomUUID());
    private static final Optional<SujetUtilisateur> CONNU = Optional.of(new SujetUtilisateur("jtremblay"));

    private static EvenementAcces evenement(EvenementAcces.Nature nature, Optional<SujetUtilisateur> sujet) {
        return new EvenementAcces(TENANT, nature, sujet, Optional.empty(), Optional.empty(), "");
    }

    @ParameterizedTest
    @EnumSource(value = EvenementAcces.Nature.class, names = {"CONNEXION_REFUSEE", "SECOND_FACTEUR_REFUSE", "REAUTHENTIFICATION_REFUSEE"})
    void doitSurveillerUnRefusDAuthentificationQuiNommeUnCompte(EvenementAcces.Nature nature) {
        // Act
        Optional<ActiviteAccesConsignee> activite = evenement(nature, CONNU).activiteSurveillee();

        // Assert
        assertThat(activite).contains(new ActiviteAccesConsignee(TENANT, "jtremblay", ActiviteAccesConsignee.Genre.ECHEC_AUTHENTIFICATION));
    }

    @Test
    void doitSurveillerUnExportDeDonnees() {
        // Act
        Optional<ActiviteAccesConsignee> activite = evenement(EvenementAcces.Nature.EXPORT_DONNEES, CONNU).activiteSurveillee();

        // Assert
        assertThat(activite).contains(new ActiviteAccesConsignee(TENANT, "jtremblay", ActiviteAccesConsignee.Genre.EXPORT));
    }

    @Test
    void doitIgnorerUnRefusSansSujetPourNeRienRetenirDUnIdentifiantInconnu() {
        // Act
        Optional<ActiviteAccesConsignee> activite = evenement(EvenementAcces.Nature.CONNEXION_REFUSEE, Optional.empty()).activiteSurveillee();

        // Assert
        assertThat(activite).isEmpty();
    }

    @ParameterizedTest
    @EnumSource(value = EvenementAcces.Nature.class, mode = EnumSource.Mode.EXCLUDE,
            names = {"CONNEXION_REFUSEE", "SECOND_FACTEUR_REFUSE", "REAUTHENTIFICATION_REFUSEE", "EXPORT_DONNEES"})
    void doitIgnorerLesAutresNatures(EvenementAcces.Nature nature) {
        // Act
        Optional<ActiviteAccesConsignee> activite = evenement(nature, CONNU).activiteSurveillee();

        // Assert
        assertThat(activite).isEmpty();
    }

    @Test
    void doitRangerChaqueNatureSurveilleeSousUnSeulGenre() {
        // Act
        long surveillees = Arrays.stream(ActiviteAccesConsignee.Genre.values()).mapToLong(genre -> EvenementAcces.natures(genre).size()).sum();

        // Assert
        assertThat(surveillees).isEqualTo(4);
        assertThat(EvenementAcces.natures(ActiviteAccesConsignee.Genre.EXPORT)).containsExactly(EvenementAcces.Nature.EXPORT_DONNEES);
    }

    @Test
    void doitExigerLeTenantLeSujetEtLeGenreDeLActivite() {
        // Arrange
        List<ThrowingCallable> constructions = List.of(() -> new ActiviteAccesConsignee(null, "s", ActiviteAccesConsignee.Genre.EXPORT),
                () -> new ActiviteAccesConsignee(TENANT, null, ActiviteAccesConsignee.Genre.EXPORT),
                () -> new ActiviteAccesConsignee(TENANT, "s", null));

        // Act & Assert
        assertThat(constructions).allSatisfy(construction -> assertThatNullPointerException().isThrownBy(construction));
    }
}
