package ca.vinaitsolution.vinafoodservice.locataire.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.ReleveLicencesLecture;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.ReleveLicencesRepository;
import ca.vinaitsolution.vinafoodservice.locataire.doublure.RelevesLicencesContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Contrat des relevés des licences contre PostgreSQL (RLS forcée, ADR 0114) ; et l'ajout seul vu de la base : le rôle applicatif ne
 * peut ni modifier ni supprimer un relevé.
 */
class RelevesLicencesAdaptateursTest extends IntegrationPostgres implements RelevesLicencesContrat {

    @Autowired
    private ReleveLicencesRepository releves;

    @Autowired
    private ReleveLicencesLecture lecture;

    @Override
    public ReleveLicencesRepository releves() {
        return releves;
    }

    @Override
    public ReleveLicencesLecture lecture() {
        return lecture;
    }

    @Override
    public LocataireId tenantInscrit() {
        UUID locataire = UUID.randomUUID();
        Jetons.inscrire(locataire);
        return new LocataireId(locataire);
    }

    @Test
    void doitAccorderAuRoleApplicatifLaLectureEtLAjoutSeulement() {
        // Act
        List<String> droits = proprietaire().sql("SELECT privilege_type FROM information_schema.role_table_grants "
                + "WHERE grantee = :role AND table_schema = 'locataire' AND table_name = 'releve_licences'")
                .param("role", ROLE_APPLICATION).query(String.class).list();

        // Assert
        assertThat(droits).containsExactlyInAnyOrder("SELECT", "INSERT");
    }

    @Test
    void doitRefuserUnReleveDUnTenantInconnuDuRegistre() {
        // Arrange
        LocataireId inconnu = new LocataireId(UUID.randomUUID());

        // Act & Assert
        assertThatExceptionOfType(DataAccessException.class)
                .isThrownBy(() -> releves.ajouter(RelevesLicencesContrat.releve(inconnu, 0, 1)));
    }
}
