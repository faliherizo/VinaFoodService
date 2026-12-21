package ca.vinaitsolution.vinafoodservice.prevision.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.PresencesConvivesPubliees;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.PresencesConvivesPublieesVue;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Port publié des présences des convives (VF-51) sur PostgreSQL : somme des repas d'un jour, bornes de période incluses, tenant isolé
 * même quand deux tenants citent le même site, nombre de requêtes indépendant du nombre de sites. La prévision des jours sans saisie
 * est éprouvée par le contrat du pilotage, seul à offrir un catalogue de repas.
 */
class PresencesConvivesPublieesAdaptateurTest extends IntegrationPostgres {

    private static final LocalDate DU = LocalDate.of(2026, 11, 2);
    private static final LocalDate AU = LocalDate.of(2026, 11, 4);

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final UUID camp = UUID.randomUUID();

    @Autowired
    private PresencesConvivesPubliees presences;

    @Autowired
    private EntityManagerFactory fabrique;

    @Test
    void doitSommerLesRepasDuJourSurLaPeriodeBornesInclusesDansLeTenantSeulement() {
        // Arrange
        presence(locataire, camp, DU, 40);
        presence(locataire, camp, DU, 35);
        presence(locataire, camp, AU, 7);
        presence(locataire, camp, DU.minusDays(1), 100);
        presence(locataire, camp, AU.plusDays(1), 100);
        presence(new LocataireId(UUID.randomUUID()), camp, DU, 500);

        // Act
        Map<UUID, PresencesConvivesPublieesVue> lues = presences.presences(locataire, demande(Set.of(camp, UUID.randomUUID())));

        // Assert
        assertThat(lues).isEqualTo(Map.of(camp, new PresencesConvivesPublieesVue(82, 0, 1)));
    }

    @Test
    void doitRendreUnSiteQuiNAQuUneCeduleCommenceeDansLaPeriode() {
        // Arrange
        UUID aVenir = UUID.randomUUID();
        UUID duVoisin = UUID.randomUUID();
        cedule(locataire, camp, AU);
        cedule(locataire, aVenir, AU.plusDays(1));
        cedule(new LocataireId(UUID.randomUUID()), duVoisin, DU);

        // Act
        Map<UUID, PresencesConvivesPublieesVue> lues = presences.presences(locataire, demande(Set.of(camp, aVenir, duVoisin)));

        // Assert
        assertThat(lues).containsOnlyKeys(camp);
    }

    @Test
    void doitLireAutantDeRequetesPourUnSiteQuePourPlusieurs() {
        // Arrange
        UUID chantier = UUID.randomUUID();
        cedule(locataire, camp, DU);
        cedule(locataire, chantier, DU);
        presence(locataire, chantier, DU, 3);
        long pourUn = requetes(Set.of(camp));

        // Act
        long pourPlusieurs = requetes(Set.of(camp, chantier, UUID.randomUUID()));

        // Assert
        assertThat(pourPlusieurs).isEqualTo(pourUn);
    }

    private long requetes(Set<UUID> sites) {
        Statistics mesures = fabrique.unwrap(SessionFactory.class).getStatistics();
        mesures.setStatisticsEnabled(true);
        long avant = mesures.getPrepareStatementCount();
        presences.presences(locataire, demande(sites));
        long apres = mesures.getPrepareStatementCount();
        mesures.setStatisticsEnabled(false);
        return apres - avant;
    }

    private static PresencesConvivesPubliees.Demande demande(Set<UUID> sites) {
        return new PresencesConvivesPubliees.Demande(sites, DU, AU);
    }

    private void presence(LocataireId tenant, UUID site, LocalDate jour, int nombre) {
        proprietaire().sql("""
                INSERT INTO prevision.presence_reelle (locataire_id, id, site_id, jour, type_repas_id, nombre, saisie_par, saisie_le)
                VALUES (:t, gen_random_uuid(), :site, :jour, gen_random_uuid(), :nombre, 'essai', now())
                """).param("t", tenant.valeur()).param("site", site).param("jour", jour).param("nombre", nombre).update();
    }

    private void cedule(LocataireId tenant, UUID site, LocalDate premiereArrivee) {
        UUID contingent = UUID.randomUUID();
        proprietaire().sql("INSERT INTO prevision.contingent (locataire_id, id, nom, effectif) VALUES (:t, :id, :nom, 20)")
                .param("t", tenant.valeur()).param("id", contingent).param("nom", "Équipe " + contingent).update();
        proprietaire().sql("""
                INSERT INTO prevision.cedule (locataire_id, id, contingent_id, site_id, jours_presents, jours_absents, premiere_arrivee)
                VALUES (:t, gen_random_uuid(), :contingent, :site, 14, 14, :arrivee)
                """).param("t", tenant.valeur()).param("contingent", contingent).param("site", site).param("arrivee", premiereArrivee)
                .update();
    }
}
