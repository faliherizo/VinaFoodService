package ca.vinaitsolution.vinafoodservice.menu.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.port.ReferencesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ReferenceMenuVue;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Contrat du port {@link ReferencesMenu} (LSP, ADR 0005), exécuté contre la doublure {@link BottinMenuFixe} et contre l'adaptateur
 * sur PostgreSQL (désignations et catalogues réels) : les valeurs, retirées comprises, du seul catalogue désigné pour l'usage ;
 * aucune valeur sans désignation.
 */
public interface ReferencesMenuContrat {

    /** Tenant qui a désigné un catalogue des types de repas (une valeur en vigueur, une retirée) et aucun catalogue des familles. */
    record JeuReferences(LocataireId locataire, UUID enVigueur, UUID retiree) {
    }

    ReferencesMenu references();

    JeuReferences jeuReferences();

    @Test
    default void doitRendreLesValeursDuCatalogueDesigneRetireesComprises() {
        // Arrange
        JeuReferences jeu = jeuReferences();

        // Act
        List<ReferenceMenuVue> types = references().valeurs(jeu.locataire(), ReferencesMenu.Usage.TYPES_REPAS);

        // Assert
        assertThat(types).extracting(ReferenceMenuVue::id, ReferenceMenuVue::estEnVigueur)
                .containsExactlyInAnyOrder(org.assertj.core.groups.Tuple.tuple(jeu.enVigueur(), true),
                        org.assertj.core.groups.Tuple.tuple(jeu.retiree(), false));
    }

    @Test
    default void doitNeProposerQueLesValeursEnVigueur() {
        // Arrange
        JeuReferences jeu = jeuReferences();

        // Act
        Set<UUID> enVigueur = references().enVigueur(jeu.locataire(), ReferencesMenu.Usage.TYPES_REPAS);

        // Assert
        assertThat(enVigueur).containsExactly(jeu.enVigueur());
    }

    @Test
    default void doitNeRienRendreSansCatalogueDesigne() {
        // Arrange
        JeuReferences jeu = jeuReferences();

        // Act
        List<ReferenceMenuVue> familles = references().valeurs(jeu.locataire(), ReferencesMenu.Usage.FAMILLES);

        // Assert
        assertThat(familles).isEmpty();
        assertThat(references().enVigueur(jeu.locataire(), ReferencesMenu.Usage.FAMILLES)).isEmpty();
    }
}
