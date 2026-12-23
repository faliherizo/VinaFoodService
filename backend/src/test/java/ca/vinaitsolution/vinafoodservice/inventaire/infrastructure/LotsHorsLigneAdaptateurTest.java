package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.critere.CriteresMouvements;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.MouvementsLecture;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.BilanLuVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.DenreeInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.DenreeLotHorsLigneVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.MouvementLuVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.PositionVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.StockSiteVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.InventaireFabrique;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.ConversionsDenree;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PriseId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.inventaire.doublure.DenreesInventaireMemoire;
import ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.publication.adaptateur.LotsHorsLigneAdaptateur;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/** Denrées offertes à la tablette pour inscrire un lot hors ligne (VF-58) : celles que le site a en stock, et elles seules. */
class LotsHorsLigneAdaptateurTest {

    private final LocataireId locataire = InventaireFabrique.locataire();
    private final SiteId site = InventaireFabrique.site();
    private final UniteId kg = InventaireFabrique.unite();
    private final DenreeId farine = InventaireFabrique.denree();
    private final DenreeId sucre = InventaireFabrique.denree();
    private final DenreeId sel = InventaireFabrique.denree();

    private DenreeInventaireVue denree(DenreeId id, String nom) {
        return new DenreeInventaireVue(id.valeur(), "C-" + nom, nom, true, new ConversionsDenree(kg, Map.of()));
    }

    private static MouvementsLecture positions(List<PositionVue> positions) {
        return new MouvementsLecture() {
            @Override
            public List<PositionVue> positionsDuSite(LocataireId locataire, SiteId site) {
                return positions;
            }

            @Override
            public List<PositionVue> positionsDesDenrees(LocataireId locataire, SiteId site, Set<DenreeId> denrees) {
                throw new UnsupportedOperationException();
            }

            @Override
            public Map<SiteId, List<PositionVue>> positionsDesSites(LocataireId locataire, Set<SiteId> sites) {
                throw new UnsupportedOperationException();
            }

            @Override
            public List<StockSiteVue> stocks(LocataireId locataire) {
                throw new UnsupportedOperationException();
            }

            @Override
            public Page<MouvementLuVue> mouvements(LocataireId locataire, SiteId site, CriteresMouvements criteres, Pagination pagination) {
                throw new UnsupportedOperationException();
            }

            @Override
            public List<BilanLuVue> bilan(LocataireId locataire, SiteId site, CriteresMouvements criteres) {
                throw new UnsupportedOperationException();
            }

            @Override
            public Optional<BigDecimal> valeurDesEcarts(LocataireId locataire, PriseId prise) {
                throw new UnsupportedOperationException();
            }
        };
    }

    @Test
    void doitNOffrirQueLesDenreesDontLeSiteADuStock() {
        // Arrange
        LotsHorsLigneAdaptateur adaptateur = new LotsHorsLigneAdaptateur(positions(List.of(
                new PositionVue(farine.valeur(), new BigDecimal("4"), BigDecimal.TEN),
                new PositionVue(sucre.valeur(), BigDecimal.ZERO, BigDecimal.ZERO),
                new PositionVue(sel.valeur(), new BigDecimal("-1"), BigDecimal.ZERO))),
                new DenreesInventaireMemoire(denree(farine, "Farine"), denree(sucre, "Sucre"), denree(sel, "Sel")), null);

        // Act
        List<DenreeLotHorsLigneVue> offertes = adaptateur.denrees(locataire, site.valeur().toString());

        // Assert
        assertThat(offertes).containsExactly(new DenreeLotHorsLigneVue(farine.valeur(), "Farine", kg.valeur()));
    }
}
