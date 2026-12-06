package ca.vinaitsolution.vinafoodservice.menu.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.port.CompositionsMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.port.PortionsServiesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.port.SurplusMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MetsComposeVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.SurplusMenuVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ServiceObserve;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypePlatId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypeRepasId;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Contrat des sources des recommandations (bottin, registre des surplus, portions servies ; VF-19), contre les doublures fixes et
 * les couches anticorruption sur PostgreSQL (LSP). Jeu : au tenant, le sauté (poulet, lait) et le poulet à la crème (poulet, lait,
 * farine), deux casseroles, et le pouding (lait), un dessert, tous actifs ; un mets sans version active.
 */
public interface SourcesRecommandationContrat {

    LocalDate JOUR = LocalDate.of(2026, 12, 7);

    /** Identifiants du jeu de l'essai. */
    record Jeu(LocataireId locataire, SiteId site, SiteId autreSite, TypePlatId casserole, Mets mets, Denrees denrees) {
    }

    /** Mets du jeu : trois actifs, un sans version active. */
    record Mets(RecetteId saute, RecetteId pouletCreme, RecetteId pouding, RecetteId inactif) {
    }

    /** Denrées du jeu. */
    record Denrees(UUID poulet, UUID lait, UUID farine) {
    }

    CompositionsMenu compositions();

    SurplusMenu surplus();

    PortionsServiesMenu portions();

    Jeu jeu();

    /** Surplus du site, de ce mets, laissé ce jour et utilisable jusqu'à cette limite ; rend son identifiant. */
    UUID inscrireSurplus(SiteId site, RecetteId recette, LocalDate jour, LocalDate limite);

    /** Portions servies d'un mets au site, ce jour et à ce repas. */
    void servir(SiteId site, ServiceObserve observe);

    @Test
    default void doitComposerLesMetsActifsDemandesSeulement() {
        // Arrange
        Mets mets = jeu().mets();

        // Act
        Map<RecetteId, MetsComposeVue> composes = compositions().composes(jeu().locataire(),
                Set.of(mets.saute(), mets.pouletCreme(), mets.inactif()));

        // Assert
        Denrees denrees = jeu().denrees();
        assertThat(composes).containsOnlyKeys(mets.saute(), mets.pouletCreme());
        assertThat(composes.get(mets.saute()).denrees()).containsExactlyInAnyOrder(denrees.poulet(), denrees.lait());
        assertThat(composes.get(mets.saute()).typePlatId()).isEqualTo(jeu().casserole().valeur());
        assertThat(composes.get(mets.pouletCreme()).nom()).isEqualTo("Poulet à la crème");
    }

    @Test
    default void doitNeRienComposerSansMetsDemande() {
        // Act
        Map<RecetteId, MetsComposeVue> composes = compositions().composes(jeu().locataire(), Set.of());

        // Assert
        assertThat(composes).isEmpty();
    }

    @Test
    default void doitProposerLesMetsActifsDuTypeParNomDansLaBorne() {
        // Act
        List<MetsComposeVue> candidats = compositions().candidats(jeu().locataire(), jeu().casserole(), 20);

        // Assert
        assertThat(candidats).extracting(MetsComposeVue::nom).containsExactly("Poulet à la crème", "Sauté");
    }

    @Test
    default void doitBornerLesCandidats() {
        // Act
        List<MetsComposeVue> candidats = compositions().candidats(jeu().locataire(), jeu().casserole(), 1);

        // Assert
        assertThat(candidats).hasSize(1);
    }

    @Test
    default void doitLireLesSurplusDuSiteEncoreUtilisablesCeJour() {
        // Arrange
        UUID utilisable = inscrireSurplus(jeu().site(), jeu().mets().saute(), JOUR.minusDays(1), JOUR.plusDays(1));
        inscrireSurplus(jeu().site(), jeu().mets().pouding(), JOUR.minusDays(3), JOUR.minusDays(1));
        inscrireSurplus(jeu().site(), jeu().mets().pouding(), JOUR.plusDays(1), JOUR.plusDays(3));
        inscrireSurplus(jeu().autreSite(), jeu().mets().saute(), JOUR, JOUR.plusDays(1));

        // Act
        List<SurplusMenuVue> surplus = surplus().utilisables(jeu().locataire(), jeu().site(), JOUR);

        // Assert
        assertThat(surplus).singleElement().satisfies(vue -> {
            assertThat(vue.id()).isEqualTo(utilisable);
            assertThat(vue.recetteId()).isEqualTo(jeu().mets().saute().valeur());
            assertThat(vue.jour()).isEqualTo(JOUR.minusDays(1));
            assertThat(vue.utiliserAuPlusTard()).isEqualTo(JOUR.plusDays(1));
        });
    }

    @Test
    default void doitLireLesPortionsServiesDuSiteSurLaPeriode() {
        // Arrange
        TypeRepasId diner = new TypeRepasId(UUID.randomUUID());
        servir(jeu().site(), new ServiceObserve(JOUR, diner, jeu().mets().saute(), new BigDecimal("30")));
        servir(jeu().site(), new ServiceObserve(JOUR.minusDays(10), diner, jeu().mets().saute(), new BigDecimal("12")));
        servir(jeu().autreSite(), new ServiceObserve(JOUR, diner, jeu().mets().pouding(), new BigDecimal("8")));

        // Act
        List<ServiceObserve> servies = portions().servies(jeu().locataire(), jeu().site(), JOUR.minusDays(7), JOUR);

        // Assert
        assertThat(servies).singleElement().satisfies(observe -> {
            assertThat(observe.jour()).isEqualTo(JOUR);
            assertThat(observe.typeRepas()).isEqualTo(diner);
            assertThat(observe.recette()).isEqualTo(jeu().mets().saute());
            assertThat(observe.servies()).isEqualByComparingTo("30");
        });
    }
}
