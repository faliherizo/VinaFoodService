package ca.vinaitsolution.vinafoodservice.synchronisation.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.entite.ParametresSynchronisation;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.politique.PolitiqueFenetreHorsLigne;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.DureeHorsLigne;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.catchThrowable;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Durée de vie hors ligne saisie, paramètres versionnés du tenant et seuil de purge du journal des clés (VF-40, ADR 0168). */
class ParametresSynchronisationTest {

    private static final Instant MAINTENANT = Instant.parse("2026-12-19T12:00:00Z");
    private static final LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());
    private static final Acteur ADMINISTRATRICE = new Acteur("admin-nord");

    @ParameterizedTest
    @NullSource
    @ValueSource(ints = {0, 721, -5})
    void doitRefuserUneDureeSaisieAbsenteOuHorsBornesSurSonChamp(Integer heures) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> DureeHorsLigne.saisie(heures))
                .satisfies(refus -> assertThat(refus.erreurs()).singleElement().satisfies(erreur -> {
                    assertThat(erreur.champ()).isEqualTo("dureeHorsLigneHeures");
                    assertThat(erreur.code()).isEqualTo("synchronisation.parametres.duree-invalide");
                }));
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 48, 720})
    void doitAdmettreUneDureeSaisieDansLesBornes(int heures) {
        // Act
        DureeHorsLigne duree = DureeHorsLigne.saisie(heures);

        // Assert
        assertThat(duree.heures()).isEqualTo(heures);
    }

    @Test
    void doitCalculerLOrigineDeLaFenetre() {
        // Act
        Instant origine = new DureeHorsLigne(24).origine(MAINTENANT);

        // Assert
        assertThat(origine).isEqualTo(MAINTENANT.minus(Duration.ofHours(24)));
    }

    @Test
    void doitPlacerLeSeuilDePurgeAvantLaFenetreToleranceDHorlogeComprise() {
        // Arrange
        PolitiqueFenetreHorsLigne fenetre = new PolitiqueFenetreHorsLigne(new DureeHorsLigne(24));

        // Act
        Instant seuil = fenetre.seuilDePurge(MAINTENANT);

        // Assert
        assertThat(seuil).isEqualTo(MAINTENANT.minus(Duration.ofHours(24)).minus(Duration.ofMinutes(5)));
    }

    @Test
    void doitPartirDeLaDureeParDefautALaVersionZero() {
        // Act
        ParametresSynchronisation parametres = ParametresSynchronisation.parDefaut(LOCATAIRE);

        // Assert
        assertThat(parametres.locataire()).isEqualTo(LOCATAIRE);
        assertThat(parametres.duree()).isEqualTo(DureeHorsLigne.PAR_DEFAUT);
        assertThat(parametres.revision().version()).isEqualTo(VersionAgregat.INITIALE);
        assertThat(parametres.revision().auteur()).isEmpty();
    }

    @Test
    void doitRemplacerLaDureeSurLaVersionLue() {
        // Arrange
        ParametresSynchronisation parametres = ParametresSynchronisation.parDefaut(LOCATAIRE);

        // Act
        parametres.remplacer(new DureeHorsLigne(24), new Modification(VersionAgregat.INITIALE, ADMINISTRATRICE, MAINTENANT));

        // Assert
        assertThat(parametres.duree()).isEqualTo(new DureeHorsLigne(24));
        assertThat(parametres.revision().version().numero()).isEqualTo(1);
        assertThat(parametres.revision().auteur()).contains(ADMINISTRATRICE);
    }

    @Test
    void doitRefuserUnRemplacementSurUneVersionDepassee() {
        // Arrange
        ParametresSynchronisation parametres = ParametresSynchronisation.parDefaut(LOCATAIRE);
        parametres.remplacer(new DureeHorsLigne(24), new Modification(VersionAgregat.INITIALE, ADMINISTRATRICE, MAINTENANT));

        // Act
        Throwable refus = catchThrowable(() -> parametres.remplacer(new DureeHorsLigne(12),
                new Modification(VersionAgregat.INITIALE, new Acteur("autre"), MAINTENANT)));

        // Assert
        assertThat(refus).isInstanceOf(ModificationConcurrente.class);
        assertThat(parametres.duree()).isEqualTo(new DureeHorsLigne(24));
    }
}
