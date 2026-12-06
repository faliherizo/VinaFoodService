package ca.vinaitsolution.vinafoodservice.menu.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.port.PopularitesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.PopulariteRepasVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

/**
 * Contrat du port {@link PopularitesMenu} (VF-17, LSP), exécuté contre la doublure et contre l'adaptateur (port publié de la
 * prévision) : une popularité par repas demandé, dans l'ordre et rattachée à son repas et à sa date ; un repas estimé a des parts
 * pour ses seuls types offerts, qui somment à environ 100 % ; un repas non estimé n'en a aucune mais publie ses facteurs.
 */
public interface PopularitesMenuContrat {

    /** Tenant, site, un repas assez observé et un repas jamais observé. */
    record JeuPopularites(LocataireId locataire, SiteId site, PopularitesMenu.RepasAEstimer estime, PopularitesMenu.RepasAEstimer nonEstime) {
    }

    PopularitesMenu popularites();

    JeuPopularites jeuPopularites();

    @Test
    default void doitRendreUnePopulariteParRepasDansLOrdreDeLaDemande() {
        // Arrange
        JeuPopularites jeu = jeuPopularites();

        // Act
        List<PopulariteRepasVue> lues = popularites().popularites(jeu.locataire(), jeu.site(), List.of(jeu.nonEstime(), jeu.estime()));

        // Assert
        assertThat(lues).extracting(PopulariteRepasVue::repas, PopulariteRepasVue::dateReference).containsExactly(
                tuple(jeu.nonEstime().repas(), jeu.nonEstime().jour()),
                tuple(jeu.estime().repas(), jeu.estime().jour()));
    }

    @Test
    default void doitDonnerAuRepasEstimeDesPartsPourSesSeulsTypesOfferts() {
        // Arrange
        JeuPopularites jeu = jeuPopularites();

        // Act
        PopulariteRepasVue lue = popularites().popularites(jeu.locataire(), jeu.site(), List.of(jeu.estime())).getFirst();

        // Assert
        assertThat(lue.estimation().estimee()).isTrue();
        assertThat(lue.estimation().observations()).isPositive();
        assertThat(lue.parts()).containsOnlyKeys(jeu.estime().typesPlat());
        assertThat(lue.parts().values().stream().reduce(BigDecimal.ZERO, BigDecimal::add)).isBetween(new BigDecimal("99.8"),
                new BigDecimal("100.2"));
    }

    @Test
    default void doitDireNonEstimeUnRepasJamaisObserveEnPubliantSesFacteurs() {
        // Arrange
        JeuPopularites jeu = jeuPopularites();

        // Act
        PopulariteRepasVue lue = popularites().popularites(jeu.locataire(), jeu.site(), List.of(jeu.nonEstime())).getFirst();

        // Assert
        assertThat(lue.estimation().estimee()).isFalse();
        assertThat(lue.parts()).isEmpty();
        assertThat(lue.facteurs()).isNotEmpty();
    }

    @Test
    default void doitNeRienRendreSansRepasDemande() {
        // Arrange
        JeuPopularites jeu = jeuPopularites();

        // Act
        List<PopulariteRepasVue> lues = popularites().popularites(jeu.locataire(), jeu.site(), List.of());

        // Assert
        assertThat(lues).isEmpty();
    }
}
