package ca.vinaitsolution.vinafoodservice.pilotage.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.entite.ParametresAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.ParametresAlertesRepository;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.NiveauCritique;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.ReglageAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAlerte;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Contrat du dépôt des paramètres des alertes, joué contre la doublure en mémoire et contre l'adaptateur PostgreSQL. */
public interface ParametresAlertesRepositoryContrat {

    Acteur PILOTE = new Acteur("pilote");
    Instant LE = Instant.parse("2026-12-05T15:00:00Z");

    ParametresAlertesRepository parametres();

    /** Tenant de l'essai, inscrit s'il le faut. */
    LocataireId locataire();

    @Test
    default void doitNeRienRendreSansEnregistrement() {
        // Act
        Optional<ParametresAlertes> lus = parametres().charger(locataire());

        // Assert
        assertThat(lus).isEmpty();
    }

    @Test
    default void doitEnregistrerPuisRemplacerReglagesEtNiveauxALaVersionLue() {
        // Arrange
        LocataireId locataire = locataire();
        UUID farine = UUID.randomUUID();
        UUID site = UUID.randomUUID();
        ParametresAlertes premiers = ParametresAlertes.parDefaut(locataire);
        premiers.remplacer(ParametresAlertes.Configuration.saisie(List.of(new ReglageAlerte(TypeAlerte.ECART, false, 15)),
                List.of(new NiveauCritique(farine, Optional.empty(), new BigDecimal("20")),
                        new NiveauCritique(farine, Optional.of(site), new BigDecimal("5.5")))),
                new Modification(VersionAgregat.INITIALE, PILOTE, LE));
        parametres().enregistrer(premiers, VersionAgregat.INITIALE);
        ParametresAlertes seconds = parametres().charger(locataire).orElseThrow();
        VersionAgregat lue = seconds.revision().version();
        seconds.remplacer(ParametresAlertes.Configuration.saisie(List.of(new ReglageAlerte(TypeAlerte.SURPLUS, true, 4)),
                List.of(new NiveauCritique(farine, Optional.of(site), new BigDecimal("7")))), new Modification(lue, PILOTE, LE));

        // Act
        parametres().enregistrer(seconds, lue);

        // Assert
        ParametresAlertes relus = parametres().charger(locataire).orElseThrow();
        assertThat(relus.revision().version()).isEqualTo(new VersionAgregat(2));
        assertThat(relus.revision().auteur()).contains(PILOTE);
        assertThat(relus.reglage(TypeAlerte.ECART)).isEqualTo(TypeAlerte.ECART.reglageParDefaut());
        assertThat(relus.reglage(TypeAlerte.SURPLUS).seuil()).isEqualTo(4);
        assertThat(relus.niveaux()).hasSize(1);
        assertThat(relus.niveauxDuSite(site).get(farine)).isEqualByComparingTo("7");
    }

    @Test
    default void doitRefuserUneVersionLueDepassee() {
        // Arrange
        LocataireId locataire = locataire();
        ParametresAlertes premiers = ParametresAlertes.parDefaut(locataire);
        premiers.remplacer(ParametresAlertes.Configuration.parDefaut(), new Modification(VersionAgregat.INITIALE, PILOTE, LE));
        parametres().enregistrer(premiers, VersionAgregat.INITIALE);
        ParametresAlertes perimes = ParametresAlertes.parDefaut(locataire);
        perimes.remplacer(ParametresAlertes.Configuration.parDefaut(), new Modification(VersionAgregat.INITIALE, PILOTE, LE));

        // Act & Assert
        assertThatThrownBy(() -> parametres().enregistrer(perimes, VersionAgregat.INITIALE)).isInstanceOf(ModificationConcurrente.class);
    }

    @Test
    default void doitRefuserUneMiseAJourSurUneVersionInconnue() {
        // Arrange
        LocataireId locataire = locataire();
        ParametresAlertes premiers = ParametresAlertes.parDefaut(locataire);
        premiers.remplacer(ParametresAlertes.Configuration.parDefaut(), new Modification(VersionAgregat.INITIALE, PILOTE, LE));
        parametres().enregistrer(premiers, VersionAgregat.INITIALE);
        ParametresAlertes avances = parametres().charger(locataire).orElseThrow();
        avances.remplacer(ParametresAlertes.Configuration.parDefaut(), new Modification(new VersionAgregat(1), PILOTE, LE));
        parametres().enregistrer(avances, new VersionAgregat(1));
        ParametresAlertes perimes = parametres().charger(locataire).orElseThrow();
        perimes.remplacer(ParametresAlertes.Configuration.parDefaut(), new Modification(new VersionAgregat(2), PILOTE, LE));

        // Act & Assert
        assertThatThrownBy(() -> parametres().enregistrer(perimes, new VersionAgregat(1))).isInstanceOf(ModificationConcurrente.class);
    }
}
