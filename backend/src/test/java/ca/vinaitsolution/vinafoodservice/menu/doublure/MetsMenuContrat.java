package ca.vinaitsolution.vinafoodservice.menu.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.port.MetsMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MetsVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypePlatId;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Contrat du port {@link MetsMenu} (LSP), exécuté contre la doublure {@link BottinMenuFixe} et contre l'adaptateur sur PostgreSQL
 * (bottin publié réel) : un mets est une recette qui a une version active ; une recette sans version active n'est jamais rendue.
 */
public interface MetsMenuContrat {

    /** Tenant, deux mets actifs du même type de plat (le premier par nom d'abord), et une recette sans version active. */
    record JeuMets(LocataireId locataire, MetsVue premier, MetsVue second, RecetteId sansVersionActive) {
    }

    MetsMenu mets();

    JeuMets jeuMets();

    @Test
    default void doitRendreLesMetsActifsDemandesSansLaRecetteSansVersionActive() {
        // Arrange
        JeuMets jeu = jeuMets();

        // Act
        Map<RecetteId, MetsVue> actifs = mets().actifs(jeu.locataire(), Set.of(new RecetteId(jeu.premier().id()),
                jeu.sansVersionActive()));

        // Assert
        assertThat(actifs).containsExactly(Map.entry(new RecetteId(jeu.premier().id()), jeu.premier()));
    }

    @Test
    default void doitNeRienRendreSansMetsDemande() {
        // Act
        Map<RecetteId, MetsVue> actifs = mets().actifs(jeuMets().locataire(), Set.of());

        // Assert
        assertThat(actifs).isEmpty();
    }

    @Test
    default void doitListerLesMetsActifsDuTypeParNom() {
        // Arrange
        JeuMets jeu = jeuMets();

        // Act
        Page<MetsVue> page = mets().mets(jeu.locataire(), Optional.of(new TypePlatId(jeu.premier().typePlatId())), new Pagination(1, 20));

        // Assert
        assertThat(page.elements()).containsExactly(jeu.premier(), jeu.second());
        assertThat(page.elements()).extracting(MetsVue::id).doesNotContain(jeu.sansVersionActive().valeur());
    }

    @Test
    default void doitRendreUnePageVidePourUnTypeSansMets() {
        // Act
        Page<MetsVue> page = mets().mets(jeuMets().locataire(), Optional.of(new TypePlatId(UUID.randomUUID())), new Pagination(1, 20));

        // Assert
        assertThat(page.elements()).isEmpty();
        assertThat(page.total()).isZero();
    }
}
