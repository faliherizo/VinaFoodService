package ca.vinaitsolution.vinafoodservice.production.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.production.application.port.BilansMetsPublies;
import ca.vinaitsolution.vinafoodservice.production.application.vue.BilanMetsPublieVue;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/**
 * Port publié des bilans de mets (VF-39) sur PostgreSQL : surplus et pertes en vigueur du même mets, au même repas, dans le même
 * tenant ; tri, période et borne ; une seule requête. Le cas d'une perte corrigée est aussi lu par le pilotage.
 */
class BilansMetsPubliesAdaptateurTest extends IntegrationPostgres {

    private static final LocalDate JOUR = LocalDate.of(2026, 11, 4);

    private final UUID tenant = UUID.randomUUID();
    private final UUID site = UUID.randomUUID();
    private final UUID repas = UUID.randomUUID();
    private final UUID recette = UUID.randomUUID();

    @Autowired
    private BilansMetsPublies bilans;

    @Autowired
    private EntityManagerFactory fabrique;

    @Test
    void doitSommerLesSurplusEtLesPertesEnVigueurDuMetsSansSeMultiplierEntreEux() {
        // Arrange
        produire(tenant, site, JOUR, "12.5");
        surplus(tenant, "2");
        surplus(tenant, "1.250");
        surplus(UUID.randomUUID(), "50");
        UUID corrigee = perte(tenant, "METS", "4", null);
        perte(tenant, "METS", "1.5", corrigee);
        perte(tenant, "METS", "0.5", null);
        perte(tenant, "DENREE", "70", null);
        perte(UUID.randomUUID(), "METS", "60", null);

        // Act
        Map<UUID, List<BilanMetsPublieVue>> lus = lire(Set.of(site));

        // Assert
        assertThat(lus).containsOnlyKeys(site);
        assertThat(lus.get(site)).singleElement().satisfies(bilan -> {
            assertThat(bilan).extracting(BilanMetsPublieVue::jour, BilanMetsPublieVue::typeRepasId, BilanMetsPublieVue::recetteId,
                    BilanMetsPublieVue::nomMets).containsExactly(JOUR, repas, recette, "Pâté chinois");
            assertThat(bilan.portions().produites()).isEqualTo(new BigDecimal("12.500"));
            assertThat(bilan.portions().surplus()).isEqualTo(new BigDecimal("3.250"));
            assertThat(bilan.portions().perdues()).isEqualTo(new BigDecimal("2.000"));
        });
    }

    @Test
    void doitRendreZeroPourCeQuiNEstPasSaisi() {
        // Arrange
        produire(tenant, site, JOUR, "8");

        // Act
        Map<UUID, List<BilanMetsPublieVue>> lus = lire(Set.of(site));

        // Assert
        assertThat(lus.get(site)).singleElement().extracting(BilanMetsPublieVue::portions).satisfies(portions -> {
            assertThat(portions.servies()).isZero();
            assertThat(portions.surplus()).isZero();
            assertThat(portions.perdues()).isZero();
        });
    }

    @Test
    void doitTrierParJourEtIgnorerHorsPeriodeHorsSiteEtLesMetsNonProduits() {
        // Arrange
        UUID chantier = UUID.randomUUID();
        produire(tenant, site, JOUR.plusDays(1), "3");
        produire(tenant, site, JOUR, "2");
        produire(tenant, site, JOUR.minusDays(1), "9");
        produire(tenant, site, JOUR.plusDays(2), "9");
        produire(tenant, chantier, JOUR, "4");
        produire(tenant, UUID.randomUUID(), JOUR, "9");
        produire(tenant, UUID.randomUUID(), JOUR, null);

        // Act
        Map<UUID, List<BilanMetsPublieVue>> lus = lire(Set.of(site, chantier));

        // Assert
        assertThat(lus).containsOnlyKeys(site, chantier);
        assertThat(lus.get(site)).extracting(BilanMetsPublieVue::jour).containsExactly(JOUR, JOUR.plusDays(1));
    }

    @Test
    void doitLireTousLesSitesEnUneRequete() {
        // Arrange
        UUID chantier = UUID.randomUUID();
        produire(tenant, site, JOUR, "2");
        produire(tenant, site, JOUR.plusDays(1), "3");
        produire(tenant, chantier, JOUR, "4");

        // Act
        long requetes = requetes(() -> lire(Set.of(site, chantier)));

        // Assert
        assertThat(requetes).as("portée du tenant et lecture").isLessThanOrEqualTo(2);
    }

    @Test
    void doitRefuserPlutotQueTronquerAuDelaDeLaBorne() {
        // Arrange
        proprietaire().sql("""
                INSERT INTO production.production (locataire_id, id, site_id, jour, type_repas_id, recette_id, nom_mets, planifiee,
                                                   produite, saisie_par, saisie_le)
                SELECT :t, gen_random_uuid(), :s, :jour, :repas, gen_random_uuid(), 'Riz', 1, 1, 'essai', now()
                FROM generate_series(0, :derniere)
                """).param("t", tenant).param("s", site).param("jour", JOUR).param("repas", repas)
                .param("derniere", BilansMetsPublies.LIGNES_MAX).update();

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> lire(Set.of(site)));
    }

    /** L'essai de la borne laisse 200 001 lignes : la base est partagée par toutes les classes d'intégration. */
    @AfterEach
    void retirerLesProductions() {
        proprietaire().sql("DELETE FROM production.production WHERE locataire_id = :t").param("t", tenant).update();
    }

    private long requetes(Runnable lecture) {
        Statistics mesures = fabrique.unwrap(SessionFactory.class).getStatistics();
        mesures.setStatisticsEnabled(true);
        long avant = mesures.getPrepareStatementCount();
        lecture.run();
        long apres = mesures.getPrepareStatementCount();
        mesures.setStatisticsEnabled(false);
        return apres - avant;
    }

    private Map<UUID, List<BilanMetsPublieVue>> lire(Set<UUID> sites) {
        return bilans.bilans(new LocataireId(tenant), new BilansMetsPublies.Demande(sites, JOUR, JOUR.plusDays(1)));
    }

    private void produire(UUID locataire, UUID lieu, LocalDate jour, String produite) {
        proprietaire().sql("""
                INSERT INTO production.production (locataire_id, id, site_id, jour, type_repas_id, recette_id, nom_mets, planifiee,
                                                   produite, saisie_par, saisie_le)
                VALUES (:t, gen_random_uuid(), :s, :jour, :repas, :r, 'Pâté chinois', 10, :produite::numeric, 'essai', now())
                """).param("t", locataire).param("s", lieu).param("jour", jour).param("repas", repas).param("r", recette)
                .param("produite", produite).update();
    }

    private void surplus(UUID locataire, String portions) {
        proprietaire().sql("""
                INSERT INTO production.surplus (locataire_id, id, site_id, jour, type_repas_id, recette_id, nom_mets, portions,
                                                utiliser_au_plus_tard, lieu_id, nom_lieu, saisie_par, saisie_le)
                VALUES (:t, gen_random_uuid(), :s, :jour, :repas, :r, 'Pâté chinois', :portions::numeric, :jour, gen_random_uuid(),
                        'Chambre froide', 'essai', now())
                """).param("t", locataire).param("s", site).param("jour", JOUR).param("repas", repas).param("r", recette)
                .param("portions", portions).update();
    }

    private UUID perte(UUID locataire, String nature, String quantite, UUID corrige) {
        UUID id = UUID.randomUUID();
        proprietaire().sql("""
                INSERT INTO production.perte (locataire_id, id, site_id, jour, type_repas_id, objet_nature, objet_id, objet_nom, quantite,
                                              unite_id, categorie_id, cause_id, valeur_partielle, depassement_confirme, corrige_id,
                                              motif_correction, saisie_par, saisie_le)
                VALUES (:t, :id, :s, :jour, :repas, :nature, :r, 'Pâté chinois', :quantite::numeric,
                        CASE WHEN :nature = 'DENREE' THEN gen_random_uuid() END, gen_random_uuid(), gen_random_uuid(), false, false,
                        :corrige::uuid, CASE WHEN :corrige::uuid IS NOT NULL THEN 'Recompté' END, 'essai', now())
                """).param("t", locataire).param("id", id).param("s", site).param("jour", JOUR).param("repas", repas)
                .param("nature", nature).param("r", recette).param("quantite", quantite).param("corrige", corrige).update();
        return id;
    }
}
