package ca.vinaitsolution.vinafoodservice.incident.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.ActiviteAccesConsignee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.incident.domaine.entite.EvenementSecurite;
import ca.vinaitsolution.vinafoodservice.incident.domaine.entite.ParametresDetection;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.EvenementSecuriteId;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.FacteursDetection;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.NatureEvenement;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.RegleDetection;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

import static ca.vinaitsolution.vinafoodservice.incident.doublure.IncidentFabrique.MAINTENANT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.catchThrowable;

/** Règles de détection d'accès anormaux (ADR 0196) : une par genre, versionnées, dépassement au-delà du seuil, facteurs. */
class DetectionDomaineTest {

    private static final LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());
    private static final RegleDetection ECHECS = new RegleDetection(10, Duration.ofMinutes(15));
    private static final RegleDetection EXPORTS = new RegleDetection(20, Duration.ofHours(1));
    private static final ParametresDetection.Reglages PLATEFORME = new ParametresDetection.Reglages(ECHECS, EXPORTS);

    @ParameterizedTest
    @CsvSource({"ECHEC_AUTHENTIFICATION, 10, 15, ECHECS_AUTHENTIFICATION_REPETES", "EXPORT, 20, 60, EXPORTS_MASSIFS"})
    void doitChoisirLaRegleEtLaNatureDuGenre(ActiviteAccesConsignee.Genre genre, int seuil, long minutes, NatureEvenement nature) {
        // Act
        RegleDetection regle = PLATEFORME.regle(genre);

        // Assert
        assertThat(regle).isEqualTo(new RegleDetection(seuil, Duration.ofMinutes(minutes)));
        assertThat(NatureEvenement.pour(genre)).isEqualTo(nature);
    }

    @ParameterizedTest
    @CsvSource({"10, false", "11, true", "0, false"})
    void doitNeDepasserQuAuDelaDuSeuil(long constate, boolean depassee) {
        // Act
        boolean resultat = ECHECS.estDepassee(constate);

        // Assert
        assertThat(resultat).isEqualTo(depassee);
    }

    @Test
    void doitPartirDesReglesDeLaPlateformeALaVersionZeroPuisLesRemplacer() {
        // Arrange
        ParametresDetection parametres = ParametresDetection.parDefaut(LOCATAIRE, PLATEFORME);
        ParametresDetection.Reglages nouveaux = new ParametresDetection.Reglages(new RegleDetection(3, Duration.ofMinutes(5)), EXPORTS);

        // Act
        parametres.remplacer(nouveaux, new Modification(VersionAgregat.INITIALE, new Acteur("rssi"), MAINTENANT));

        // Assert
        assertThat(parametres.locataire()).isEqualTo(LOCATAIRE);
        assertThat(parametres.reglages()).isEqualTo(nouveaux);
        assertThat(parametres.revision().version()).isEqualTo(new VersionAgregat(1));
        assertThat(parametres.revision().auteur()).contains(new Acteur("rssi"));
    }

    @Test
    void doitRefuserUnRemplacementPrepareSurUneAutreVersion() {
        // Arrange
        ParametresDetection parametres = ParametresDetection.parDefaut(LOCATAIRE, PLATEFORME);
        Modification perimee = new Modification(new VersionAgregat(4), new Acteur("rssi"), MAINTENANT);

        // Act
        Throwable refus = catchThrowable(() -> parametres.remplacer(PLATEFORME, perimee));

        // Assert
        assertThat(refus).isInstanceOf(ModificationConcurrente.class);
        assertThat(parametres.revision().version()).isEqualTo(VersionAgregat.INITIALE);
    }

    @Test
    void doitExigerLesDeuxReglesEtDesFacteurs() {
        // Arrange
        List<ThrowingCallable> constructions = List.of(() -> new ParametresDetection.Reglages(null, EXPORTS),
                () -> new ParametresDetection.Reglages(ECHECS, null), () -> new FacteursDetection(3, null),
                () -> ParametresDetection.parDefaut(LOCATAIRE, PLATEFORME).remplacer(null,
                        new Modification(VersionAgregat.INITIALE, new Acteur("rssi"), MAINTENANT)));

        // Act & Assert
        assertThat(constructions).allSatisfy(construction -> assertThatNullPointerException().isThrownBy(construction));
    }

    @Test
    void doitRefuserUnNombreConstateNegatif() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new FacteursDetection(-1, ECHECS));
    }

    @Test
    void doitPorterLesFacteursDansLOrigineDeLEvenement() {
        // Arrange
        FacteursDetection facteurs = new FacteursDetection(11, ECHECS);

        // Act
        EvenementSecurite.Origine origine = new EvenementSecurite.Origine(new EvenementSecuriteId(UUID.randomUUID()), LOCATAIRE,
                NatureEvenement.ECHECS_AUTHENTIFICATION_REPETES, "sujet-1", MAINTENANT, java.util.Optional.of(facteurs));

        // Assert
        assertThat(origine.facteurs()).contains(facteurs);
        assertThatNullPointerException().isThrownBy(() -> new EvenementSecurite.Origine(origine.id(), LOCATAIRE, origine.nature(), "sujet-1",
                MAINTENANT, null));
    }
}
