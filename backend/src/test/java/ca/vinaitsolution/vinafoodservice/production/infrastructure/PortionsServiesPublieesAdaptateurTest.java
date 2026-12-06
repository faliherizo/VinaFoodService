package ca.vinaitsolution.vinafoodservice.production.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.production.application.port.PortionsServiesPubliees;
import ca.vinaitsolution.vinafoodservice.production.application.vue.PortionServieVue;
import ca.vinaitsolution.vinafoodservice.production.domaine.exception.LecturePortionsTropVaste;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Portions servies de plusieurs sites publiées en une lecture (VF-34b, ADR 0163) sur PostgreSQL réel : regroupées par site, triées
 * par jour, un site sans service absent, la borne appliquée à chaque site et refusée explicitement au-delà.
 */
class PortionsServiesPublieesAdaptateurTest extends IntegrationPostgres {

    private static final LocalDate JOUR = LocalDate.of(2026, 11, 20);

    @Autowired
    private PortionsServiesPubliees portions;
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final UUID camp = UUID.randomUUID();
    private final UUID chantier = UUID.randomUUID();
    private final UUID diner = UUID.randomUUID();

    @Test
    void doitRendreLesPortionsServiesDeChaqueSiteEnUneLecture() {
        // Arrange
        servir(camp, JOUR.plusDays(1), 12);
        servir(camp, JOUR, 31);
        servir(chantier, JOUR, 7);
        servir(chantier, JOUR.plusDays(5), 99);
        servir(UUID.randomUUID(), JOUR, 50);

        // Act
        Map<UUID, List<PortionServieVue>> servies = portions.serviesDesSites(locataire, new PortionsServiesPubliees.DemandeSites(
                Set.of(camp, chantier, UUID.randomUUID()), JOUR, JOUR.plusDays(1)));

        // Assert
        assertThat(servies).containsOnlyKeys(camp, chantier);
        assertThat(servies.get(camp)).extracting(PortionServieVue::jour).containsExactly(JOUR, JOUR.plusDays(1));
        assertThat(servies.get(chantier)).singleElement().satisfies(vue -> assertThat(vue.servies()).isEqualByComparingTo("7"));
    }

    @Test
    void doitNeRienLireSansSite() {
        // Act
        Map<UUID, List<PortionServieVue>> servies = portions.serviesDesSites(locataire, new PortionsServiesPubliees.DemandeSites(
                Set.of(), JOUR, JOUR));

        // Assert
        assertThat(servies).isEmpty();
    }

    @Test
    void doitRefuserUneLectureAuDelaDeLaBorneDUnSite() {
        // Arrange
        proprietaire().sql("""
                INSERT INTO production.production (locataire_id, id, site_id, jour, type_repas_id, recette_id, nom_mets, planifiee,
                                                   produite, servie, saisie_par, saisie_le)
                SELECT :t, gen_random_uuid(), :s, :jour, :repas, gen_random_uuid(), 'Mets', 1, 1, 1, 'essai', now()
                FROM generate_series(1, :lignes)
                """).param("t", locataire.valeur()).param("s", camp).param("jour", JOUR).param("repas", diner)
                .param("lignes", PortionsServiesPubliees.LIGNES_MAX + 1).update();
        PortionsServiesPubliees.DemandeSites demande = new PortionsServiesPubliees.DemandeSites(Set.of(camp, chantier), JOUR, JOUR);

        // Act & Assert
        assertThatExceptionOfType(LecturePortionsTropVaste.class).isThrownBy(() -> portions.serviesDesSites(locataire, demande));
    }

    private void servir(UUID site, LocalDate jour, int servies) {
        proprietaire().sql("""
                INSERT INTO production.production (locataire_id, id, site_id, jour, type_repas_id, recette_id, nom_mets, planifiee,
                                                   produite, servie, saisie_par, saisie_le)
                VALUES (:t, gen_random_uuid(), :s, :jour, :repas, gen_random_uuid(), 'Mets', 100, 100, :servie, 'essai', now())
                """).param("t", locataire.valeur()).param("s", site).param("jour", jour).param("repas", diner).param("servie", servies)
                .update();
    }
}
