package ca.vinaitsolution.vinafoodservice.integration.infrastructure;

import ca.vinaitsolution.vinafoodservice.integration.application.port.LotRepriseLecture;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.LotReprise;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.LotRepriseRepository;
import ca.vinaitsolution.vinafoodservice.integration.doublure.LotRepriseLectureContrat;
import ca.vinaitsolution.vinafoodservice.integration.doublure.LotRepriseRepositoryContrat;
import ca.vinaitsolution.vinafoodservice.integration.doublure.RepriseFabrique;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Contrats des lots de reprise contre PostgreSQL, et ce que seule la base garantit (VF-29 ; ADR 0136) : RLS forcée, et le rôle
 * applicatif ne supprime ni un lot ni son fichier.
 */
class ReprisesPostgresTest extends IntegrationPostgres implements LotRepriseRepositoryContrat, LotRepriseLectureContrat {

    @Autowired
    private LotRepriseRepository lots;

    @Autowired
    private LotRepriseLecture lecture;

    @Override
    public LotRepriseRepository depot() {
        return lots;
    }

    @Override
    public LotRepriseRepository ecriture() {
        return lots;
    }

    @Override
    public LotRepriseLecture lecture() {
        return lecture;
    }

    @Test
    void doitConserverLeFichierDeposeDansSaTablePropre() {
        // Arrange
        LotReprise lot = RepriseFabrique.lot(RepriseFabrique.locataire(), 1);

        // Act
        lots.ajouter(lot);

        // Assert
        assertThat(proprietaire().sql("SELECT octet_length(contenu) FROM integration.fichier_lot WHERE lot_id = :lot")
                .param("lot", lot.id().valeur()).query(Integer.class).single()).isEqualTo(RepriseFabrique.FICHIER.length);
    }

    @Test
    void doitRefuserAuRoleApplicatifDeSupprimerUnLotOuDeReecrireSonFichier() {
        // Act
        List<Boolean> privileges = proprietaire().sql("""
                        SELECT has_table_privilege(:role, 'integration.lot_reprise', 'DELETE')
                            OR has_table_privilege(:role, 'integration.fichier_lot', 'DELETE')
                            OR has_table_privilege(:role, 'integration.fichier_lot', 'UPDATE')
                            OR has_table_privilege(:role, 'integration.ligne_lot', 'DELETE')
                            OR has_column_privilege(:role, 'integration.lot_reprise', 'type', 'UPDATE')
                            OR has_column_privilege(:role, 'integration.ligne_lot', 'numero', 'UPDATE')""")
                .param("role", ROLE_APPLICATION).query(Boolean.class).list();

        // Assert
        assertThat(privileges).containsExactly(false);
    }

    @Test
    void doitForcerLaSecuriteParLigneSurChaqueTable() {
        // Act
        List<Boolean> forcees = proprietaire().sql("""
                        SELECT relforcerowsecurity FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace
                        WHERE n.nspname = 'integration' AND c.relkind = 'r' ORDER BY c.relname""").query(Boolean.class).list();

        // Assert
        assertThat(forcees).containsExactly(true, true, true, true);
    }
}
