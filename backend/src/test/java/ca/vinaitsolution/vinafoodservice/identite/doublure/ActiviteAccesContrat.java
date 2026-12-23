package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ActiviteAcces;
import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.ActiviteAccesConsignee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.EvenementAcces;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Contrat de l'activité d'un sujet au journal des accès (ADR 0196), exécuté contre la doublure et contre PostgreSQL (LSP) : seules les
 * natures du genre, de ce sujet, depuis l'instant inclus, dans ce tenant, sont comptées ; la plus ancienne est rendue.
 */
public interface ActiviteAccesContrat {

    Instant MIDI = Instant.parse("2026-11-12T17:00:00Z");

    ActiviteAcces activite();

    /** Une entrée du journal des accès, à cet instant ; sujet absent pour un identifiant inconnu. */
    void consigner(LocataireId locataire, EvenementAcces.Nature nature, Optional<String> sujet, Instant horodatage);

    @Test
    default void doitCompterLesRefusDuSujetDepuisLInstantInclusEtRendreLePremier() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        consigner(locataire, EvenementAcces.Nature.CONNEXION_REFUSEE, Optional.of("jtremblay"), MIDI.minusSeconds(1));
        consigner(locataire, EvenementAcces.Nature.CONNEXION_REFUSEE, Optional.of("jtremblay"), MIDI);
        consigner(locataire, EvenementAcces.Nature.SECOND_FACTEUR_REFUSE, Optional.of("jtremblay"), MIDI.plusSeconds(60));
        consigner(locataire, EvenementAcces.Nature.REAUTHENTIFICATION_REFUSEE, Optional.of("jtremblay"), MIDI.plusSeconds(120));
        consigner(locataire, EvenementAcces.Nature.CONNEXION_REUSSIE, Optional.of("jtremblay"), MIDI.plusSeconds(180));
        consigner(locataire, EvenementAcces.Nature.EXPORT_DONNEES, Optional.of("jtremblay"), MIDI.plusSeconds(180));
        consigner(locataire, EvenementAcces.Nature.CONNEXION_REFUSEE, Optional.of("mgagnon"), MIDI.plusSeconds(180));
        consigner(locataire, EvenementAcces.Nature.CONNEXION_REFUSEE, Optional.empty(), MIDI.plusSeconds(180));

        // Act
        ActiviteAcces.Constat constat = activite().constater(locataire, "jtremblay", ActiviteAccesConsignee.Genre.ECHEC_AUTHENTIFICATION, MIDI);

        // Assert
        assertThat(constat).isEqualTo(new ActiviteAcces.Constat(3, Optional.of(MIDI)));
    }

    @Test
    default void doitCompterLesExportsDuSujetSeulement() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        consigner(locataire, EvenementAcces.Nature.EXPORT_DONNEES, Optional.of("jtremblay"), MIDI.plusSeconds(30));
        consigner(locataire, EvenementAcces.Nature.EXPORT_DONNEES, Optional.of("jtremblay"), MIDI.plusSeconds(10));
        consigner(locataire, EvenementAcces.Nature.CONNEXION_REFUSEE, Optional.of("jtremblay"), MIDI.plusSeconds(5));

        // Act
        ActiviteAcces.Constat constat = activite().constater(locataire, "jtremblay", ActiviteAccesConsignee.Genre.EXPORT, MIDI);

        // Assert
        assertThat(constat).isEqualTo(new ActiviteAcces.Constat(2, Optional.of(MIDI.plusSeconds(10))));
    }

    @Test
    default void doitTaireLActiviteDUnAutreTenantEtRendreUnConstatVide() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        consigner(locataire, EvenementAcces.Nature.CONNEXION_REFUSEE, Optional.of("jtremblay"), MIDI);

        // Act
        ActiviteAcces.Constat autre = activite().constater(new LocataireId(UUID.randomUUID()), "jtremblay",
                ActiviteAccesConsignee.Genre.ECHEC_AUTHENTIFICATION, MIDI.minusSeconds(3600));

        // Assert
        assertThat(autre).isEqualTo(new ActiviteAcces.Constat(0, Optional.empty()));
    }
}
