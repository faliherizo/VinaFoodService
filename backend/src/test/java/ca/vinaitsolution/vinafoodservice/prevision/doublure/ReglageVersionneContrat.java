package ca.vinaitsolution.vinafoodservice.prevision.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

/**
 * Contrat commun aux réglages versionnés du module (popularité, quantités recommandées) : une ligne par tenant, écrite sur la version
 * lue (ADR 0040), jamais par-dessus l'écriture d'un autre. Exécuté contre la doublure et contre PostgreSQL (LSP).
 */
public interface ReglageVersionneContrat<P> {

    Instant LE = Instant.parse("2026-11-10T15:00:00Z");

    Optional<P> charger(LocataireId locataire);

    void enregistrer(P parametres, VersionAgregat versionLue);

    P parDefaut(LocataireId locataire);

    /** Remplace le réglage par un réglage d'essai dont la fenêtre vaut {@code fenetre} jours. */
    void remplacer(P parametres, int fenetre, Modification modification);

    /** Le réglage entier, comparable par valeur. */
    Object reglage(P parametres);

    Revision revision(P parametres);

    private P ecrit(LocataireId locataire, int fenetre, long versionLue) {
        P parametres = charger(locataire).orElseGet(() -> parDefaut(locataire));
        remplacer(parametres, fenetre, new Modification(revision(parametres).version(), PrevisionFabrique.AUTEUR, LE.plusSeconds(fenetre)));
        enregistrer(parametres, new VersionAgregat(versionLue));
        return parametres;
    }

    @Test
    default void doitNeRienRendreAvantLaPremiereEcriture() {
        // Act
        Optional<P> lus = charger(new LocataireId(UUID.randomUUID()));

        // Assert
        assertThat(lus).isEmpty();
    }

    @Test
    default void doitRelireLeReglagePuisSonRemplacementDansSonTenantSeulement() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        LocataireId autre = new LocataireId(UUID.randomUUID());
        P temoin = ecrit(autre, 90, 0);
        P premier = ecrit(locataire, 60, 0);
        P relu = charger(locataire).orElseThrow();

        // Act
        P second = ecrit(locataire, 75, 1);

        // Assert
        assertThat(reglage(relu)).isEqualTo(reglage(premier));
        assertThat(revision(relu)).isEqualTo(revision(premier));
        assertThat(reglage(charger(locataire).orElseThrow())).isEqualTo(reglage(second));
        assertThat(revision(charger(locataire).orElseThrow())).isEqualTo(new Revision(new VersionAgregat(2),
                Optional.of(PrevisionFabrique.AUTEUR), LE.plusSeconds(75)));
        assertThat(reglage(charger(autre).orElseThrow())).isEqualTo(reglage(temoin));
    }

    @Test
    default void doitRefuserUneSecondePremiereEcritureEnNommantLAuteur() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        P enregistre = ecrit(locataire, 60, 0);

        // Act
        Throwable secondePremiere = catchThrowable(() -> ecrit(locataire, 61, 0));

        // Assert
        assertThat(secondePremiere).isInstanceOfSatisfying(ModificationConcurrente.class,
                conflit -> assertThat(conflit.sujetAuteur()).contains(PrevisionFabrique.AUTEUR.sujet()));
        assertThat(reglage(charger(locataire).orElseThrow())).isEqualTo(reglage(enregistre));
    }

    @Test
    default void doitRefuserUneVersionDepasseeEnGardantLeReglageEnregistre() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        ecrit(locataire, 60, 0);
        P enregistre = ecrit(locataire, 61, 1);

        // Act
        Throwable depassee = catchThrowable(() -> ecrit(locataire, 62, 1));

        // Assert
        assertThat(depassee).isInstanceOfSatisfying(ModificationConcurrente.class,
                conflit -> assertThat(conflit.sujetAuteur()).contains(PrevisionFabrique.AUTEUR.sujet()));
        assertThat(reglage(charger(locataire).orElseThrow())).isEqualTo(reglage(enregistre));
    }

    @Test
    default void doitRefuserUneVersionLueSansReglageEnregistreSansNommerDAuteur() {
        // Act
        Throwable refus = catchThrowable(() -> ecrit(new LocataireId(UUID.randomUUID()), 60, 3));

        // Assert
        assertThat(refus).isInstanceOfSatisfying(ModificationConcurrente.class, conflit -> assertThat(conflit.sujetAuteur()).isEmpty());
    }
}
