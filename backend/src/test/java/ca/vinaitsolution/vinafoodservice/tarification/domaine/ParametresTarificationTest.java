package ca.vinaitsolution.vinafoodservice.tarification.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.entite.ParametresTarification;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.SeuilVariation;
import ca.vinaitsolution.vinafoodservice.tarification.doublure.TarificationFabrique;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Paramètres de tarification (VF-03, CA-8) : seuil de 25 % à la version 0 par défaut, remplacé sur la version lue. */
class ParametresTarificationTest {

    private final LocataireId locataire = TarificationFabrique.locataire();

    @Test
    void doitDonnerLeSeuilParDefautALaVersionInitialeSansAuteur() {
        // Act
        ParametresTarification parametres = ParametresTarification.parDefaut(locataire);

        // Assert
        assertThat(parametres).isEqualTo(new ParametresTarification(locataire, new SeuilVariation(25),
                new Revision(VersionAgregat.INITIALE, Optional.empty(), Instant.EPOCH)));
    }

    @Test
    void doitRemplacerLeSeuilALaVersionSuivante() {
        // Arrange
        ParametresTarification parametres = ParametresTarification.parDefaut(locataire);

        // Act
        ParametresTarification remplaces = parametres.remplacer(new SeuilVariation(40), TarificationFabrique.surVersion(0));

        // Assert
        assertThat(remplaces).isEqualTo(new ParametresTarification(locataire, new SeuilVariation(40), new Revision(new VersionAgregat(1),
                Optional.of(TarificationFabrique.AUTEUR), TarificationFabrique.INSTANT.plusSeconds(60))));
    }

    @Test
    void doitRefuserUnRemplacementPrepareSurUneVersionDepassee() {
        // Arrange
        ParametresTarification parametres = TarificationFabrique.parametres(locataire, 40);
        SeuilVariation seuil = new SeuilVariation(10);

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class)
                .isThrownBy(() -> parametres.remplacer(seuil, TarificationFabrique.surVersion(0)));
    }
}
