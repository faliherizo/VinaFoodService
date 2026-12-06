package ca.vinaitsolution.vinafoodservice.prevision.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.PresencesReellesPubliees;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.PresenceReellePublieeVue;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Présences réelles publiées aux autres modules (VF-31, EF-63) sur PostgreSQL réel : celles d'un site sur la période, par jour ; un
 * site absent ou mal formé, une période inversée ou plus longue que la borne ne rendent rien.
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
    void doitPublierLesPresencesDuSiteSurLaPeriodeParJour() {
        // Arrange
        saisir(camp, JOUR, 146);
        saisir(camp, JOUR.minusDays(1), 143);
        saisir(camp, JOUR.minusDays(10), 140);
        saisir(UUID.randomUUID(), JOUR, 99);

        // Act
        List<PresenceReellePublieeVue> presences = publiees.presencesReelles(locataire, camp.toString(), JOUR.minusDays(1), JOUR);

        // Assert
        assertThat(presences).containsExactly(new PresenceReellePublieeVue(JOUR.minusDays(1), diner, 143),
                new PresenceReellePublieeVue(JOUR, diner, 146));
    }

    @Test
    void doitNeRienRendreHorsDuContratDeLecture() {
        // Arrange
        saisir(camp, JOUR, 146);

        // Act
        List<PresenceReellePublieeVue> malForme = publiees.presencesReelles(locataire, "camp", JOUR, JOUR);

        // Assert
        assertThat(malForme).isEmpty();
        assertThat(publiees.presencesReelles(locataire, null, JOUR, JOUR)).isEmpty();
        assertThat(publiees.presencesReelles(locataire, camp.toString(), JOUR, JOUR.minusDays(1))).isEmpty();
        assertThat(publiees.presencesReelles(locataire, camp.toString(), JOUR.minusDays(PresencesReellesPubliees.JOURS_MAXIMUM), JOUR))
                .isEmpty();
    }
}
