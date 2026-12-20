package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.PresencesConvivesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.doublure.PresencesConvivesPilotageContrat;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.PresencesConvivesPubliees;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Le contrat des présences des convives vues du pilotage sur PostgreSQL (VF-51) : présences réelles, cédules et effectifs des
 * contingents, deux types de repas en vigueur (et un retiré) au catalogue désigné ; RLS ; bornes du port publié.
 */
class PresencesConvivesPilotageAdaptateurTest extends IntegrationPostgres implements PresencesConvivesPilotageContrat {

    @Autowired
    private PresencesConvivesPilotage presences;

    @Autowired
    private PresencesConvivesPubliees publiees;

    private final JdbcClient base = proprietaire();

    @Override
    public PresencesConvivesPilotage presences() {
        return presences;
    }

    @Override
    public LocataireId tenant() {
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        UUID catalogue = UUID.randomUUID();
        base.sql("INSERT INTO referentiel.catalogue (locataire_id, id, code, libelles) VALUES (:t, :c, 'REPAS', "
                + "CAST('{\"fr-CA\": \"Repas\"}' AS jsonb))").param("t", locataire.valeur()).param("c", catalogue).update();
        repas(locataire, catalogue, "DINER", null);
        repas(locataire, catalogue, "SOUPER", null);
        repas(locataire, catalogue, "COLLATION", LocalDate.of(2020, 1, 1));
        base.sql("INSERT INTO referentiel.designation_catalogue (locataire_id, role, catalogue_id) VALUES (:t, 'prevision.types-repas', :c)")
                .param("t", locataire.valeur()).param("c", catalogue).update();
        return locataire;
    }

    @Override
    public void presenceReelle(LocataireId locataire, UUID site, LocalDate jour, int nombre) {
        base.sql("""
                INSERT INTO prevision.presence_reelle (locataire_id, id, site_id, jour, type_repas_id, nombre, saisie_par, saisie_le)
                VALUES (:t, gen_random_uuid(), :site, :jour, gen_random_uuid(), :nombre, 'essai', now())
                """).param("t", locataire.valeur()).param("site", site).param("jour", jour).param("nombre", nombre).update();
    }

    @Override
    public void cedule(LocataireId locataire, UUID site, int effectif, LocalDate premiereArrivee) {
        UUID contingent = UUID.randomUUID();
        base.sql("INSERT INTO prevision.contingent (locataire_id, id, nom, effectif) VALUES (:t, :id, :nom, :effectif)")
                .param("t", locataire.valeur()).param("id", contingent).param("nom", "Équipe " + contingent).param("effectif", effectif)
                .update();
        base.sql("""
                INSERT INTO prevision.cedule (locataire_id, id, contingent_id, site_id, jours_presents, jours_absents, premiere_arrivee)
                VALUES (:t, gen_random_uuid(), :contingent, :site, 14, 0, :arrivee)
                """).param("t", locataire.valeur()).param("contingent", contingent).param("site", site).param("arrivee", premiereArrivee)
                .update();
    }

    @Test
    void doitRefuserUnePeriodeDePlusDUnAn() {
        // Arrange
        Set<UUID> site = Set.of(UUID.randomUUID());
        PresencesConvivesPubliees.Demande demande = new PresencesConvivesPubliees.Demande(site, PREMIER,
                PREMIER.plusDays(PresencesConvivesPubliees.JOURS_MAXIMUM));

        // Act & Assert
        assertThatThrownBy(() -> publiees.presences(tenant(), demande)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void doitRefuserUnePeriodeInversee() {
        // Arrange
        PresencesConvivesPubliees.Demande demande = new PresencesConvivesPubliees.Demande(Set.of(UUID.randomUUID()), TROISIEME,
                PREMIER);

        // Act & Assert
        assertThatThrownBy(() -> publiees.presences(tenant(), demande)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void doitRefuserPlusDeDeuxCentsSites() {
        // Arrange
        Set<UUID> trop = IntStream.range(0, PresencesConvivesPubliees.SITES_MAX + 1).mapToObj(rang -> UUID.randomUUID())
                .collect(Collectors.toSet());
        PresencesConvivesPubliees.Demande demande = new PresencesConvivesPubliees.Demande(trop, PREMIER, TROISIEME);

        // Act & Assert
        assertThatThrownBy(() -> publiees.presences(tenant(), demande)).isInstanceOf(IllegalArgumentException.class);
    }

    private void repas(LocataireId locataire, UUID catalogue, String code, LocalDate retireLe) {
        base.sql("INSERT INTO referentiel.valeur_catalogue (locataire_id, id, catalogue_id, code, libelles, ordre, effet_du, effet_au) "
                        + "VALUES (:t, gen_random_uuid(), :c, :code, CAST('{\"fr-CA\": \"Repas\"}' AS jsonb), 1, DATE '2000-01-01', :au)")
                .param("t", locataire.valeur()).param("c", catalogue).param("code", code).param("au", retireLe).update();
    }
}
