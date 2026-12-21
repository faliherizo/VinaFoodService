package ca.vinaitsolution.vinafoodservice.integration.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.integration.application.port.LotRepriseLecture;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.CompteursLotVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ErreurLigneLotVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.LigneLotVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.LotRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.RapportLotVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.LotReprise;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.LotRepriseRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.LotRepriseId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.StatutLigneReprise;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Contrat des projections des lots de reprise, exécuté contre la doublure et contre PostgreSQL (LSP) : lots du plus récent au plus
 * ancien, lignes dans l'ordre du fichier avec leurs erreurs, filtre par statut, rapport entier, rien d'un autre tenant.
 */
public interface LotRepriseLectureContrat {

    LotRepriseRepository ecriture();

    LotRepriseLecture lecture();

    private LotReprise enregistre(LocataireId locataire, int numero) {
        LotReprise lot = RepriseFabrique.lot(locataire, numero);
        ecriture().ajouter(lot);
        return lot;
    }

    @Test
    default void doitListerLesLotsDuPlusRecentAuPlusAncien() {
        // Arrange
        LocataireId locataire = RepriseFabrique.locataire();
        enregistre(locataire, 1);
        LotReprise second = enregistre(locataire, 2);
        enregistre(RepriseFabrique.locataire(), 1);

        // Act
        Page<LotRepriseVue> page = lecture().lots(locataire, new Pagination(1, 1));

        // Assert
        assertThat(page.total()).isEqualTo(2);
        assertThat(page.elements()).singleElement().satisfies(vue -> assertThat(vue).isEqualTo(new LotRepriseVue(second.id().valeur(),
                2, "denrees", false, Optional.empty(), "VALIDE_AVEC_ERREURS", new CompteursLotVue(2, 1, 0, 0, 1),
                new LotRepriseVue.Instants(RepriseFabrique.INSTANT, Optional.empty(), 0), 0)));
    }

    @Test
    default void doitLireUnLotAppliqueAvecSaVersionEtSaDerniereApplication() {
        // Arrange
        LotReprise lot = enregistre(RepriseFabrique.locataire(), 1);
        ecriture().mettreAJour(lot.appliquer(List.of(RepriseFabrique.appliquee(2, "REP-1"), RepriseFabrique.rejetee(3, "REP-2")),
                RepriseFabrique.application()), VersionAgregat.INITIALE);

        // Act
        Optional<LotRepriseVue> vue = lecture().lot(lot.locataire(), lot.id());

        // Assert
        assertThat(vue).get().satisfies(lu -> {
            assertThat(lu.etat()).isEqualTo("APPLIQUE");
            assertThat(lu.compteurs()).isEqualTo(new CompteursLotVue(2, 0, 0, 1, 1));
            assertThat(lu.instants().appliqueLe()).contains(RepriseFabrique.application().le());
            assertThat(lu.version()).isEqualTo(1);
        });
    }

    @Test
    default void doitTaireLaProjectionDUnLotDUnAutreTenant() {
        // Arrange
        LotReprise lot = enregistre(RepriseFabrique.locataire(), 1);

        // Act
        Optional<LotRepriseVue> vue = lecture().lot(RepriseFabrique.locataire(), lot.id());

        // Assert
        assertThat(vue).isEmpty();
        assertThat(lecture().rapport(RepriseFabrique.locataire(), lot.id())).isEmpty();
    }

    @Test
    default void doitListerLesLignesDansLOrdreDuFichierAvecLeursErreurs() {
        // Arrange
        LotReprise lot = enregistre(RepriseFabrique.locataire(), 1);

        // Act
        Page<LigneLotVue> page = lecture().lignes(lot.locataire(), lot.id(), Optional.empty(), new Pagination(1, 20));

        // Assert
        assertThat(page.total()).isEqualTo(2);
        assertThat(page.elements()).containsExactly(new LigneLotVue(2, "A_APPLIQUER", "REP-1", List.of()),
                new LigneLotVue(3, "REJETEE", "REP-2", List.of(new ErreurLigneLotVue(Optional.of("categorie"), RepriseFabrique.ERREUR),
                        new ErreurLigneLotVue(Optional.empty(), "integration.ligne.colonnes"))));
    }

    @Test
    default void doitFiltrerLesLignesParStatut() {
        // Arrange
        LotReprise lot = enregistre(RepriseFabrique.locataire(), 1);

        // Act
        Page<LigneLotVue> page = lecture().lignes(lot.locataire(), lot.id(), Optional.of(StatutLigneReprise.REJETEE),
                new Pagination(1, 20));

        // Assert
        assertThat(page.total()).isEqualTo(1);
        assertThat(page.elements()).extracting(LigneLotVue::numero).containsExactly(3);
    }

    @Test
    default void doitRendreUnePageVidePourUnLotInconnu() {
        // Act
        Page<LigneLotVue> page = lecture().lignes(RepriseFabrique.locataire(), new LotRepriseId(UUID.randomUUID()), Optional.empty(),
                new Pagination(1, 20));

        // Assert
        assertThat(page.elements()).isEmpty();
        assertThat(page.total()).isZero();
    }

    @Test
    default void doitRendreLeRapportEntierDUnLot() {
        // Arrange
        LotReprise lot = enregistre(RepriseFabrique.locataire(), 4);

        // Act
        Optional<RapportLotVue> rapport = lecture().rapport(lot.locataire(), lot.id());

        // Assert
        assertThat(rapport).get().satisfies(lu -> {
            assertThat(lu.numero()).isEqualTo(4);
            assertThat(lu.type()).isEqualTo("denrees");
            assertThat(lu.lignes()).extracting(LigneLotVue::numero).containsExactly(2, 3);
            assertThat(lu.lignes().get(1).erreurs()).hasSize(2);
        });
    }
}
