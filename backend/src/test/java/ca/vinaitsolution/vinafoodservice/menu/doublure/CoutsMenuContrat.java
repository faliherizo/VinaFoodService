package ca.vinaitsolution.vinafoodservice.menu.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.port.CoutsMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CoutMetsVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Contrat du port {@link CoutsMenu} (LSP, ADR 0121), exécuté contre la doublure {@link BottinMenuFixe} et contre l'adaptateur sur
 * PostgreSQL (port publié du coût de revient) : un coût partiel est toujours dit partiel — jamais présenté comme un coût complet de
 * 0 $ — et n'est pas classé ; une recette sans version active est absente.
 */
public interface CoutsMenuContrat {

    /** Tenant, site et date des prix ; un mets entièrement chiffré, un mets au coût partiel, une recette sans version active. */
    record JeuCouts(LocataireId locataire, SiteId site, LocalDate jour, RecetteId complet, RecetteId partiel, RecetteId sansVersionActive) {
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
}
