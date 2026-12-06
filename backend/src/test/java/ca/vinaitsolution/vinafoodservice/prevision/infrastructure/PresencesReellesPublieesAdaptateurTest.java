package ca.vinaitsolution.vinafoodservice.prevision.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.PresencesReellesPubliees;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.PresenceReellePublieeVue;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/**
 * Présences réelles publiées aux autres modules (VF-31, VF-34b, EF-63) sur PostgreSQL réel : celles de chaque site demandé sur la
 * période, par jour, en une lecture ; un site absent ou mal formé, une période inversée ou plus longue que la borne ne rendent rien ;
 * au-delà de la borne d'un site, un refus explicite.
 */
class PresencesReellesPublieesAdaptateurTest extends IntegrationPostgres {

    private static final LocalDate JOUR = LocalDate.of(2026, 12, 3);

    @Autowired
    private PresencesReellesPubliees publiees;
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final UUID camp = UUID.randomUUID();
    private final UUID diner = UUID.randomUUID();

    private void saisir(UUID site, LocalDate jour, int nombre) {
        proprietaire().sql("INSERT INTO prevision.presence_reelle (locataire_id, id, site_id, jour, type_repas_id, nombre, saisie_par, "
                        + "saisie_le) VALUES (:t, :id, :site, :jour, :repas, :nombre, 'chef', now())")
                .param("t", locataire.valeur()).param("id", UUID.randomUUID()).param("site", site).param("jour", jour)
                .param("repas", diner).param("nombre", nombre).update();
    }

    @Test
    void doitPublierLesPresencesDeChaqueSiteSurLaPeriodeParJourEnUneLecture() {
        // Arrange
        UUID chantier = UUID.randomUUID();
        saisir(camp, JOUR, 146);
        saisir(camp, JOUR.minusDays(1), 143);
        saisir(camp, JOUR.minusDays(10), 140);
        saisir(chantier, JOUR, 52);
        saisir(UUID.randomUUID(), JOUR, 99);

        // Act
        Map<String, List<PresenceReellePublieeVue>> presences = publiees.presencesReelles(locataire, Set.of(camp.toString(),
                chantier.toString()), JOUR.minusDays(1), JOUR);

        // Assert
        assertThat(presences).containsOnlyKeys(camp.toString(), chantier.toString());
        assertThat(presences.get(camp.toString())).containsExactly(new PresenceReellePublieeVue(JOUR.minusDays(1), diner, 143),
                new PresenceReellePublieeVue(JOUR, diner, 146));
        assertThat(presences.get(chantier.toString())).containsExactly(new PresenceReellePublieeVue(JOUR, diner, 52));
    }

    @Test
    void doitNeRienRendreHorsDuContratDeLecture() {
        // Arrange
        saisir(camp, JOUR, 146);
        Set<String> illisibles = new HashSet<>(Arrays.asList(null, "camp"));

        // Act
        Map<String, List<PresenceReellePublieeVue>> malFormes = publiees.presencesReelles(locataire, illisibles, JOUR, JOUR);

        // Assert
        assertThat(malFormes).isEmpty();
        assertThat(publiees.presencesReelles(locataire, Set.of(camp.toString()), JOUR, JOUR.minusDays(1))).isEmpty();
        assertThat(publiees.presencesReelles(locataire, Set.of(camp.toString()), JOUR.minusDays(PresencesReellesPubliees.JOURS_MAXIMUM),
                JOUR)).isEmpty();
    }

    @Test
    void doitIgnorerUnSiteMalFormeParmiDesSitesLisibles() {
        // Arrange
        saisir(camp, JOUR, 146);

        // Act
        Map<String, List<PresenceReellePublieeVue>> presences = publiees.presencesReelles(locataire, Set.of("camp", camp.toString()),
                JOUR, JOUR);

        // Assert
        assertThat(presences).containsOnlyKeys(camp.toString());
    }

    @Test
    void doitRefuserUneLectureAuDelaDeLaBorneDUnSite() {
        // Arrange
        proprietaire().sql("INSERT INTO prevision.presence_reelle (locataire_id, id, site_id, jour, type_repas_id, nombre, saisie_par, "
                        + "saisie_le) SELECT :t, gen_random_uuid(), :site, :jour, gen_random_uuid(), 1, 'volume', now() "
                        + "FROM generate_series(0, :borne) AS n")
                .param("t", locataire.valeur()).param("site", camp).param("jour", JOUR)
                .param("borne", PresencesReellesPubliees.PRESENCES_MAX).update();
        Set<String> sites = Set.of(camp.toString());

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> publiees.presencesReelles(locataire, sites, JOUR, JOUR))
                .withMessageContaining("au plus " + PresencesReellesPubliees.PRESENCES_MAX);
    }
}
