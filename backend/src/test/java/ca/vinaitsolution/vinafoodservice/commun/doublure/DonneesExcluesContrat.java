package ca.vinaitsolution.vinafoodservice.commun.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.port.DonneesExclues;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.DonneeExclueVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** Contrat du port {@link DonneesExclues} (VF-39, ADR 0167), joué contre la doublure en mémoire et contre l'adaptateur du pilotage. */
public interface DonneesExcluesContrat {

    LocalDate JOUR = LocalDate.of(2026, 12, 3);

    DonneesExclues exclusions();

    LocataireId locataire();

    LocataireId autreLocataire();

    /** Exclut cette donnée des calculs pour le tenant. */
    void exclure(LocataireId locataire, DonneeExclueVue donnee);

    @Test
    default void doitRendreLesDonneesExcluesDesSitesEtDesJoursDemandes() {
        // Arrange
        UUID site = UUID.randomUUID();
        UUID autreSite = UUID.randomUUID();
        UUID diner = UUID.randomUUID();
        DonneeExclueVue presence = new DonneeExclueVue(DonneeExclueVue.Nature.PRESENCE, site, JOUR, diner);
        DonneeExclueVue production = new DonneeExclueVue(DonneeExclueVue.Nature.PRODUCTION, site, JOUR.plusDays(1), diner);
        exclure(locataire(), presence);
        exclure(locataire(), production);
        exclure(locataire(), new DonneeExclueVue(DonneeExclueVue.Nature.PRESENCE, site, JOUR.plusDays(5), diner));
        exclure(locataire(), new DonneeExclueVue(DonneeExclueVue.Nature.PRESENCE, autreSite, JOUR, diner));
        exclure(autreLocataire(), new DonneeExclueVue(DonneeExclueVue.Nature.PRESENCE, site, JOUR.minusDays(1), diner));

        // Act
        List<DonneeExclueVue> lues = exclusions().exclues(locataire(), new DonneesExclues.Demande(Set.of(site), JOUR.minusDays(1),
                JOUR.plusDays(1)));

        // Assert
        assertThat(lues).containsExactlyInAnyOrder(presence, production);
    }

    @Test
    default void doitNeRienRendreSansSite() {
        // Arrange
        exclure(locataire(), new DonneeExclueVue(DonneeExclueVue.Nature.PRESENCE, UUID.randomUUID(), JOUR, UUID.randomUUID()));

        // Act
        List<DonneeExclueVue> lues = exclusions().exclues(locataire(), new DonneesExclues.Demande(Set.of(), JOUR, JOUR));

        // Assert
        assertThat(lues).isEmpty();
    }

    @Test
    default void doitRefuserUneDemandeAuxSitesTropNombreux() {
        // Arrange
        Set<UUID> sites = Stream.generate(UUID::randomUUID).limit(DonneesExclues.SITES_MAX + 1L).collect(Collectors.toSet());

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new DonneesExclues.Demande(sites, JOUR, JOUR));
    }

    @Test
    default void doitRefuserUnePeriodeInversee() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new DonneesExclues.Demande(Set.of(), JOUR, JOUR.minusDays(1)));
    }

    @Test
    default void doitRefuserUnePeriodeTropLongue() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new DonneesExclues.Demande(Set.of(), JOUR,
                JOUR.plusDays(DonneesExclues.JOURS_MAX)));
    }
}
