package ca.vinaitsolution.vinafoodservice.integration.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.application.port.LotRepriseLecture;
import ca.vinaitsolution.vinafoodservice.integration.application.port.UniteDeTravailReprise;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.LotReprise;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.LotRepriseRepository;
import ca.vinaitsolution.vinafoodservice.integration.doublure.LotRepriseLectureContrat;
import ca.vinaitsolution.vinafoodservice.integration.doublure.LotRepriseRepositoryContrat;
import ca.vinaitsolution.vinafoodservice.integration.doublure.RepriseFabrique;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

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

    @Autowired
    private UniteDeTravailReprise transaction;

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

    /**
     * Deux dépôts simultanés du même tenant : le second attend, sous le verrou du tenant, que le premier ait validé son lot, puis
     * lit le numéro suivant. Sans le verrou, tous deux lisaient le même maximum et le second heurtait {@code lot_reprise_numero_uk}.
     */
    @Test
    void doitNumeroterSansDoublonDeuxDepotsSimultanesDuMemeTenant() throws Exception {
        // Arrange
        LocataireId locataire = RepriseFabrique.locataire();
        CountDownLatch premierNumeroLu = new CountDownLatch(1);
        CountDownLatch secondNumeroLu = new CountDownLatch(1);
        CompletableFuture<Integer> premier = CompletableFuture.supplyAsync(() -> transaction.executer(() -> {
            int numero = lots.prochainNumero(locataire);
            premierNumeroLu.countDown();
            attendre(secondNumeroLu);
            lots.ajouter(RepriseFabrique.lot(locataire, numero));
            return numero;
        }));
        attendre(premierNumeroLu);

        // Act
        int second = transaction.executer(() -> {
            int numero = lots.prochainNumero(locataire);
            secondNumeroLu.countDown();
            lots.ajouter(RepriseFabrique.lot(locataire, numero));
            return numero;
        });

        // Assert
        assertThat(List.of(premier.get(30, TimeUnit.SECONDS), second)).containsExactly(1, 2);
    }

    /** Laisse au second dépôt le temps de lire son numéro s'il n'est pas retenu par le verrou ; sinon, l'attente expire sans erreur. */
    private static void attendre(CountDownLatch signal) {
        try {
            signal.await(2, TimeUnit.SECONDS);
        } catch (InterruptedException interruption) {
            Thread.currentThread().interrupt();
        }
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
        assertThat(forcees).hasSize(16).containsOnly(true);
    }
}
