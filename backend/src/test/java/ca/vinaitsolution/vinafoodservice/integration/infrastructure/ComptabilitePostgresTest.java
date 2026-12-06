package ca.vinaitsolution.vinafoodservice.integration.infrastructure;

import ca.vinaitsolution.vinafoodservice.integration.application.port.ConnecteurComptableLecture;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ChargementComptableRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ConnecteurComptableRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.CorrespondanceRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.EnvoiComptableRepository;
import ca.vinaitsolution.vinafoodservice.integration.doublure.ComptabiliteRepositoryContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Contrat des échanges comptables contre PostgreSQL (VF-27), et ce que seule la base garantit : aucune colonne de secret ni de jeton,
 * chargements et quarantaine en ajout seul pour le rôle applicatif.
 */
class ComptabilitePostgresTest extends IntegrationPostgres implements ComptabiliteRepositoryContrat {

    @Autowired
    private ConnecteurComptableRepository connecteurs;

    @Autowired
    private CorrespondanceRepository correspondances;

    @Autowired
    private EnvoiComptableRepository envois;

    @Autowired
    private ChargementComptableRepository chargements;

    @Autowired
    private ConnecteurComptableLecture lecture;

    @Override
    public ConnecteurComptableRepository connecteursComptables() {
        return connecteurs;
    }

    @Override
    public CorrespondanceRepository correspondancesComptables() {
        return correspondances;
    }

    @Override
    public EnvoiComptableRepository envoisComptables() {
        return envois;
    }

    @Override
    public ChargementComptableRepository chargementsComptables() {
        return chargements;
    }

    @Override
    public ConnecteurComptableLecture lectureComptable() {
        return lecture;
    }

    @Test
    void doitRefuserAuRoleApplicatifDeModifierOuSupprimerLeJournalDesChargements() {
        // Act
        List<Boolean> privileges = proprietaire().sql("""
                        SELECT has_table_privilege(:role, 'integration.chargement_comptable', 'UPDATE')
                            OR has_table_privilege(:role, 'integration.chargement_comptable', 'DELETE')
                            OR has_table_privilege(:role, 'integration.ligne_rejetee_comptable', 'UPDATE')
                            OR has_table_privilege(:role, 'integration.ligne_rejetee_comptable', 'DELETE')
                            OR has_table_privilege(:role, 'integration.envoi_comptable', 'DELETE')""")
                .param("role", ROLE_APPLICATION).query(Boolean.class).list();

        // Assert
        assertThat(privileges).containsExactly(false);
    }

    @Test
    void doitNeStockerAucunSecretNiJetonDAcces() {
        // Act
        List<String> colonnes = proprietaire().sql("""
                        SELECT column_name FROM information_schema.columns
                         WHERE table_schema = 'integration' AND table_name = 'connecteur_comptable'
                           AND (column_name LIKE '%secret%' OR column_name LIKE '%token%' OR column_name LIKE '%mot_de_passe%')""")
                .query(String.class).list();

        // Assert
        assertThat(colonnes).containsExactly("secret_reference");
    }
}
