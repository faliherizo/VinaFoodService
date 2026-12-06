package ca.vinaitsolution.vinafoodservice.organisation.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.RepertoireLieuxStockage;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.LieuStockageVue;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.Installation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.InstallationRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.LieuStockageRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.CodeStructure;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.Description;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.LieuStockageId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.NomStructure;
import ca.vinaitsolution.vinafoodservice.organisation.doublure.OrganisationFabrique;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

/**
 * Port publié des lieux de stockage (VF-13) sur PostgreSQL réel (RLS forcée) : les lieux du site du seul tenant ; un identifiant
 * mal formé ou étranger ne désigne aucun site.
 */
class RepertoireLieuxStockageAdaptateurTest extends IntegrationPostgres {

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());

    @Autowired
    private RepertoireLieuxStockage repertoire;

    @Autowired
    private InstallationRepository installations;

    @Autowired
    private LieuStockageRepository lieux;

    private Installation camp;

    @BeforeEach
    void ouvrirUnCampEtSaChambreFroide() {
        camp = OrganisationFabrique.installation(locataire, "CAMP");
        installations.ajouter(camp);
        lieux.ajouter(camp.ouvrirLieuStockage(new LieuStockageId(UUID.randomUUID()),
                new Description(new CodeStructure("FROID"), new NomStructure("Chambre froide")), Optional.empty()));
    }

    @Test
    void doitRendreLesLieuxDuSiteDuTenant() {
        // Act
        List<LieuStockageVue> vues = repertoire.lieux(locataire, camp.id().valeur().toString());

        // Assert
        assertThat(vues).extracting(LieuStockageVue::code, LieuStockageVue::nom).containsExactly(
                tuple("FROID", "Chambre froide"));
    }

    @Test
    void doitIgnorerUnIdentifiantMalForme() {
        // Act
        List<LieuStockageVue> vues = repertoire.lieux(locataire, "pas-un-uuid");

        // Assert
        assertThat(vues).isEmpty();
    }

    @Test
    void doitTaireLesLieuxAUnAutreTenant() {
        // Act
        List<LieuStockageVue> vues = repertoire.lieux(new LocataireId(UUID.randomUUID()), camp.id().valeur().toString());

        // Assert
        assertThat(vues).isEmpty();
    }
}
