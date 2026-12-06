package ca.vinaitsolution.vinafoodservice.pilotage.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.entite.ParametresAnomalies;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.ParametresAnomaliesRepository;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.ReglageAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAnomalie;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Contrat du dépôt des paramètres des anomalies, joué contre la doublure en mémoire et contre l'adaptateur PostgreSQL. */
public interface ParametresAnomaliesRepositoryContrat {

    Acteur PILOTE = new Acteur("pilote");
    Instant LE = Instant.parse("2026-12-05T15:00:00Z");

    ParametresAnomaliesRepository parametres();

    LocataireId locataire();

    @Test
    default void doitNeRienRendreSansEnregistrement() {
        // Act
        Optional<ParametresAnomalies> lus = parametres().charger(locataire());

        // Assert
        assertThat(lus).isEmpty();
    }

    @Test
    default void doitEnregistrerPuisRemplacerLesReglagesALaVersionLue() {
        // Arrange
        LocataireId locataire = locataire();
        ParametresAnomalies premiers = ParametresAnomalies.parDefaut(locataire);
        premiers.remplacer(ParametresAnomalies.saisis(List.of(new ReglageAnomalie(TypeAnomalie.ECART_HORS_NORME, false, 50, 30))),
                new Modification(VersionAgregat.INITIALE, PILOTE, LE));
        parametres().enregistrer(premiers, VersionAgregat.INITIALE);
        ParametresAnomalies seconds = parametres().charger(locataire).orElseThrow();
        VersionAgregat lue = seconds.revision().version();
        seconds.remplacer(ParametresAnomalies.saisis(List.of(new ReglageAnomalie(TypeAnomalie.CORRECTIONS_REPETEES, true, 5, 12))),
                new Modification(lue, PILOTE, LE));

        // Act
        parametres().enregistrer(seconds, lue);

        // Assert
        ParametresAnomalies relus = parametres().charger(locataire).orElseThrow();
        assertThat(relus.revision().version()).isEqualTo(new VersionAgregat(2));
        assertThat(relus.revision().auteur()).contains(PILOTE);
        assertThat(relus.reglage(TypeAnomalie.ECART_HORS_NORME)).isEqualTo(TypeAnomalie.ECART_HORS_NORME.reglageParDefaut());
        assertThat(relus.reglage(TypeAnomalie.CORRECTIONS_REPETEES)).isEqualTo(
                new ReglageAnomalie(TypeAnomalie.CORRECTIONS_REPETEES, true, 5, 12));
    }

    @Test
    default void doitRefuserUneVersionLueDepassee() {
        // Arrange
        LocataireId locataire = locataire();
        ParametresAnomalies premiers = ParametresAnomalies.parDefaut(locataire);
        premiers.remplacer(Map.of(), new Modification(VersionAgregat.INITIALE, PILOTE, LE));
        parametres().enregistrer(premiers, VersionAgregat.INITIALE);
        ParametresAnomalies perimes = ParametresAnomalies.parDefaut(locataire);
        perimes.remplacer(Map.of(), new Modification(VersionAgregat.INITIALE, PILOTE, LE));

        // Act & Assert
        assertThatThrownBy(() -> parametres().enregistrer(perimes, VersionAgregat.INITIALE)).isInstanceOf(ModificationConcurrente.class);
    }

    @Test
    default void doitRefuserUneMiseAJourSurUneVersionInconnue() {
        // Arrange
        LocataireId locataire = locataire();
        ParametresAnomalies premiers = ParametresAnomalies.parDefaut(locataire);
        premiers.remplacer(Map.of(), new Modification(VersionAgregat.INITIALE, PILOTE, LE));
        parametres().enregistrer(premiers, VersionAgregat.INITIALE);
        ParametresAnomalies avances = parametres().charger(locataire).orElseThrow();
        avances.remplacer(Map.of(), new Modification(new VersionAgregat(1), PILOTE, LE));
        parametres().enregistrer(avances, new VersionAgregat(1));
        ParametresAnomalies perimes = parametres().charger(locataire).orElseThrow();
        perimes.remplacer(Map.of(), new Modification(new VersionAgregat(2), PILOTE, LE));

        // Act & Assert
        assertThatThrownBy(() -> parametres().enregistrer(perimes, new VersionAgregat(1))).isInstanceOf(ModificationConcurrente.class);
    }
}
