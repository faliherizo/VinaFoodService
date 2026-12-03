package ca.vinaitsolution.vinafoodservice.locataire.infrastructure;

import ca.vinaitsolution.vinafoodservice.locataire.application.port.RepertoireLocatairesActifs;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Tenants actifs lus en portée plateforme (ADR 0011) pour les traitements planifiés (MT-08 a) : un tenant suspendu est exclu, le registre se parcourt page par page. */
class RepertoireLocatairesActifsAdaptateurTest extends IntegrationPostgres {

    @Autowired
    private RepertoireLocatairesActifs repertoire;

    @Test
    void doitRendreLesTenantsInscritsNonSuspendus() {
        // Arrange
        UUID actif = UUID.randomUUID();
        UUID suspendu = UUID.randomUUID();
        Jetons.inscrire(actif);
        Jetons.inscrire(suspendu);
        proprietaire().sql("UPDATE locataire.locataire SET motif_suspension = 'essai' WHERE locataire_id = :l").param("l", suspendu).update();

        long precedents = proprietaire().sql("SELECT count(*) FROM locataire.locataire WHERE motif_suspension IS NULL AND locataire_id < :l")
                .param("l", actif).query(Long.class).single();
        long attendus = proprietaire().sql("SELECT count(*) FROM locataire.locataire WHERE motif_suspension IS NULL").query(Long.class).single();
        Pagination pageDuTenant = new Pagination((int) (precedents / Pagination.TAILLE_MAXIMALE) + 1, Pagination.TAILLE_MAXIMALE);

        // Act
        Page<String> actifs = repertoire.actifs(pageDuTenant);

        // Assert
        assertThat(actifs.elements()).contains(actif.toString()).doesNotContain(suspendu.toString()).isSorted();
        assertThat(actifs.total()).isEqualTo(attendus);
    }
}
