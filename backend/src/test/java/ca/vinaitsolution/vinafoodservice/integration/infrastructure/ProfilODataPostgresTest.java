package ca.vinaitsolution.vinafoodservice.integration.infrastructure;

import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ProfilODataRepository;
import ca.vinaitsolution.vinafoodservice.integration.doublure.ProfilODataRepositoryContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Contrat du profil OData contre PostgreSQL (VF-47), et ce que seule la base garantit : RLS forcée, aucune suppression permise. */
class ProfilODataPostgresTest extends IntegrationPostgres implements ProfilODataRepositoryContrat {

    @Autowired
    private ProfilODataRepository profils;

    @Override
    public ProfilODataRepository profilsOData() {
        return profils;
    }

    @Test
    void doitForcerLaRlsEtRefuserLaSuppressionAuRoleApplicatif() {
        // Act
        List<Boolean> garanties = proprietaire().sql("""
                        SELECT c.relforcerowsecurity AND NOT has_table_privilege(:role, 'integration.profil_odata', 'DELETE')
                        FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace
                        WHERE n.nspname = 'integration' AND c.relname = 'profil_odata'""")
                .param("role", ROLE_APPLICATION).query(Boolean.class).list();

        // Assert
        assertThat(garanties).containsExactly(true);
    }
}
