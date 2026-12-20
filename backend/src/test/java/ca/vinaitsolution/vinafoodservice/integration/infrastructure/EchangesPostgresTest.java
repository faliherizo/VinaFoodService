package ca.vinaitsolution.vinafoodservice.integration.infrastructure;

import ca.vinaitsolution.vinafoodservice.integration.application.port.ConnecteurLecture;
import ca.vinaitsolution.vinafoodservice.integration.application.port.EchangeLecture;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.AvisLivraisonRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ConnecteurRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.EchangeRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.EnvoiBonRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ListeHotesAutorisesRepository;
import ca.vinaitsolution.vinafoodservice.integration.doublure.ConnecteurRepositoryContrat;
import ca.vinaitsolution.vinafoodservice.integration.doublure.EchangesRepositoryContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Contrats des échanges fournisseurs contre PostgreSQL (VF-28), et ce que seule la base garantit : aucune colonne de secret, avis et
 * journal en ajout seul pour le rôle applicatif.
 */
class EchangesPostgresTest extends IntegrationPostgres implements ConnecteurRepositoryContrat, EchangesRepositoryContrat {

    @Autowired
    private ConnecteurRepository connecteurs;

    @Autowired
    private ListeHotesAutorisesRepository hotes;

    @Autowired
    private ConnecteurLecture lecture;

    @Autowired
    private EchangeRepository journal;

    @Autowired
    private EnvoiBonRepository envois;

    @Autowired
    private AvisLivraisonRepository avis;

    @Autowired
    private EchangeLecture lectureEchanges;

    @Override
    public ConnecteurRepository connecteurs() {
        return connecteurs;
    }

    @Override
    public ListeHotesAutorisesRepository hotes() {
        return hotes;
    }

    @Override
    public ConnecteurLecture lecture() {
        return lecture;
    }

    @Override
    public EchangeRepository journal() {
        return journal;
    }

    @Override
    public EnvoiBonRepository envois() {
        return envois;
    }

    @Override
    public AvisLivraisonRepository avis() {
        return avis;
    }

    @Override
    public EchangeLecture lectureEchanges() {
        return lectureEchanges;
    }

    @Test
    void doitRefuserAuRoleApplicatifDeModifierOuSupprimerUnAvisOuLeJournal() {
        // Act
        List<Boolean> privileges = proprietaire().sql("""
                        SELECT has_table_privilege(:role, 'integration.avis_livraison', 'UPDATE')
                            OR has_table_privilege(:role, 'integration.avis_livraison', 'DELETE')
                            OR has_table_privilege(:role, 'integration.echange', 'UPDATE')
                            OR has_table_privilege(:role, 'integration.echange', 'DELETE')
                            OR has_table_privilege(:role, 'integration.envoi_bon', 'DELETE')
                            OR has_column_privilege(:role, 'integration.envoi_bon', 'contenu', 'UPDATE')""")
                .param("role", ROLE_APPLICATION).query(Boolean.class).list();

        // Assert
        assertThat(privileges).containsExactly(false);
    }

    /**
     * Seule la référence du secret est gardée, jamais sa valeur. {@code envoi_secret} (profil OData, VF-47) ne dit que le mode
     * d'envoi : la contrainte {@code profil_odata_envoi_ck} la borne à {@code BASIC} ou {@code CORPS}, ce qui exclut tout secret.
     */
    @Test
    void doitNeGarderAucuneColonneDeSecret() {
        // Act
        List<String> colonnes = proprietaire().sql("""
                        SELECT column_name FROM information_schema.columns WHERE table_schema = 'integration'
                        AND column_name LIKE '%secret%'""").query(String.class).list();

        // Assert
        assertThat(colonnes).containsOnly("secret_reference", "envoi_secret");
    }

    @Test
    void doitBornerLeModeDEnvoiDuSecretABasicOuCorps() {
        // Act
        String modeEnvoi = proprietaire().sql("""
                        SELECT pg_get_constraintdef(oid) FROM pg_constraint WHERE conname = 'profil_odata_envoi_ck'""")
                .query(String.class).single();

        // Assert
        assertThat(modeEnvoi).contains("envoi_secret", "'BASIC'", "'CORPS'");
    }
}
