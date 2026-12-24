package ca.vinaitsolution.vinafoodservice.menu.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.port.CoutsMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CoutMetsVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CoutVarianteVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MetsServi;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.VarianteServie;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

/**
 * Contrat du port {@link CoutsMenu} (LSP, ADR 0121), exécuté contre la doublure {@link BottinMenuFixe} et contre l'adaptateur sur
 * PostgreSQL (port publié du coût de revient) : un coût partiel est toujours dit partiel — jamais présenté comme un coût complet de
 * 0 $ — et n'est pas classé ; une recette sans version active est absente.
 */
public interface CoutsMenuContrat {

    /**
     * Tenant, site et date des prix ; un mets entièrement chiffré, un mets au coût partiel, une recette sans version active, et un
     * gabarit dont la denrée {@code substitut} remplace l'ingrédient de rang 1 (VF-89).
     */
    record JeuCouts(LocataireId locataire, SiteId site, LocalDate jour, RecetteId complet, RecetteId partiel, RecetteId sansVersionActive,
                    RecetteId gabarit, UUID substitut) {
    }

    CoutsMenu couts();

    JeuCouts jeuCouts();

    @Test
    default void doitChiffrerLeMetsCompletAUnCoutPositifNonPartiel() {
        // Arrange
        JeuCouts jeu = jeuCouts();

        // Act
        Map<RecetteId, CoutMetsVue> lus = couts().couts(jeu.locataire(), jeu.site(), jeu.jour(), Set.of(jeu.complet()));

        // Assert
        assertThat(lus.get(jeu.complet())).satisfies(cout -> {
            assertThat(cout.estPartiel()).isFalse();
            assertThat(cout.coutParPortion()).isGreaterThan(BigDecimal.ZERO);
            assertThat(cout.recetteId()).isEqualTo(jeu.complet().valeur());
        });
    }

    @Test
    default void doitDirePartielUnCoutPartielSansLeClasser() {
        // Arrange
        JeuCouts jeu = jeuCouts();

        // Act
        Map<RecetteId, CoutMetsVue> lus = couts().couts(jeu.locataire(), jeu.site(), jeu.jour(), Set.of(jeu.partiel()));

        // Assert
        assertThat(lus.get(jeu.partiel())).extracting(CoutMetsVue::estPartiel, cout -> cout.intervalle().isPresent())
                .containsExactly(true, false);
    }

    @Test
    default void doitOmettreLaRecetteSansVersionActive() {
        // Arrange
        JeuCouts jeu = jeuCouts();

        // Act
        Map<RecetteId, CoutMetsVue> lus = couts().couts(jeu.locataire(), jeu.site(), jeu.jour(),
                Set.of(jeu.complet(), jeu.sansVersionActive()));

        // Assert
        assertThat(lus).containsOnlyKeys(jeu.complet());
    }

    @Test
    default void doitNeRienChiffrerSansMetsDemande() {
        // Arrange
        JeuCouts jeu = jeuCouts();

        // Act
        Map<RecetteId, CoutMetsVue> couts = couts().couts(jeu.locataire(), jeu.site(), jeu.jour(), Set.of());

        // Assert
        assertThat(couts).isEmpty();
    }

    @Test
    default void doitChiffrerUneVarianteServiePrevueParLaVersionActive() {
        // Arrange
        JeuCouts jeu = jeuCouts();
        MetsServi servi = new MetsServi(jeu.gabarit(), new VarianteServie(new TreeMap<>(Map.of(1, jeu.substitut()))));

        // Act
        Map<MetsServi, CoutVarianteVue> lus = couts().variantes(jeu.locataire(), jeu.site(), jeu.jour(), Set.of(servi));

        // Assert
        assertThat(lus.get(servi)).satisfies(lu -> {
            assertThat(lu.etat()).isEqualTo(CoutVarianteVue.Etat.APPLICABLE);
            assertThat(lu.cout()).get().extracting(CoutMetsVue::recetteId).isEqualTo(jeu.gabarit().valeur());
        });
    }

    @Test
    default void doitDireNonPrevueSansLaChiffrerUneVarianteQueLaVersionActiveNePrevoitPas() {
        // Arrange
        JeuCouts jeu = jeuCouts();
        MetsServi autreDenree = new MetsServi(jeu.gabarit(), new VarianteServie(new TreeMap<>(Map.of(1, UUID.randomUUID()))));
        MetsServi autreRang = new MetsServi(jeu.gabarit(), new VarianteServie(new TreeMap<>(Map.of(2, jeu.substitut()))));

        // Act
        Map<MetsServi, CoutVarianteVue> lus = couts().variantes(jeu.locataire(), jeu.site(), jeu.jour(), Set.of(autreDenree, autreRang));

        // Assert
        assertThat(lus.values()).extracting(CoutVarianteVue::etat, lu -> lu.cout().isPresent())
                .containsOnly(tuple(CoutVarianteVue.Etat.NON_PREVUE, false));
        assertThat(lus).hasSize(2);
    }

    @Test
    default void doitDireSansVersionActiveLaVarianteDUneRecetteSansVersionActive() {
        // Arrange
        JeuCouts jeu = jeuCouts();
        MetsServi servi = new MetsServi(jeu.sansVersionActive(), new VarianteServie(new TreeMap<>(Map.of(1, jeu.substitut()))));

        // Act
        Map<MetsServi, CoutVarianteVue> lus = couts().variantes(jeu.locataire(), jeu.site(), jeu.jour(), Set.of(servi));

        // Assert
        assertThat(lus.get(servi)).extracting(CoutVarianteVue::etat, lu -> lu.cout().isPresent())
                .containsExactly(CoutVarianteVue.Etat.SANS_VERSION_ACTIVE, false);
    }

    @Test
    default void doitNeRienChiffrerSansVarianteDemandee() {
        // Arrange
        JeuCouts jeu = jeuCouts();

        // Act
        Map<MetsServi, CoutVarianteVue> lus = couts().variantes(jeu.locataire(), jeu.site(), jeu.jour(), Set.of());

        // Assert
        assertThat(lus).isEmpty();
    }
}
