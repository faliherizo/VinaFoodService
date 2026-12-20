package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.AvisAlertesLecture;
import ca.vinaitsolution.vinafoodservice.pilotage.doublure.AvisAlertesContrat;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.AvisAlertesRepository;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AvisAlerte;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class AvisAlertesAdaptateurTest extends IntegrationPostgres implements AvisAlertesContrat {

    @Autowired
    private AvisAlertesRepository ecriture;
    @Autowired
    private AvisAlertesLecture lecture;
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final LocataireId autre = new LocataireId(UUID.randomUUID());

    @Override
    public AvisAlertesRepository ecriture() {
        return ecriture;
    }

    @Override
    public AvisAlertesLecture lecture() {
        return lecture;
    }

    @Override
    public LocataireId locataire() {
        return locataire;
    }

    @Override
    public LocataireId autreLocataire() {
        return autre;
    }

    @Test
    void doitTaireUnAvisDUnTypeQueLeLogicielNeConnaitPlus() {
        // Arrange
        proprietaire().sql("""
                INSERT INTO pilotage.avis_alerte (locataire_id, id, destinataire, cle, type, site_id, emis_le)
                VALUES (:l, gen_random_uuid(), 'chef', 'RETIRE:LOT:x:y', 'RETIRE', gen_random_uuid(), now())
                """).param("l", locataire.valeur()).update();

        // Act
        Page<AvisAlerte> page = lecture.avis(locataire, "chef", new Pagination(1, 20));

        // Assert
        assertThat(page.elements()).isEmpty();
    }

    @Test
    void doitNAccorderAuRoleApplicatifQueLaModificationDeLaLecture() {
        // Act
        List<Boolean> privileges = proprietaire().sql("""
                        SELECT has_table_privilege(:role, 'pilotage.avis_alerte', 'DELETE')
                            OR has_column_privilege(:role, 'pilotage.avis_alerte', 'cle', 'UPDATE')
                            OR has_column_privilege(:role, 'pilotage.avis_alerte', 'destinataire', 'UPDATE')""")
                .param("role", ROLE_APPLICATION).query(Boolean.class).list();

        // Assert
        assertThat(privileges).containsExactly(false);
        assertThat(proprietaire().sql("SELECT has_column_privilege(:role, 'pilotage.avis_alerte', 'lu_le', 'UPDATE')")
                .param("role", ROLE_APPLICATION).query(Boolean.class).single()).isTrue();
    }
}
