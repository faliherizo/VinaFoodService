package ca.vinaitsolution.vinafoodservice.menu.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.port.VariantesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.GabaritMetsVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.VarianteServie;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Contrat du port {@link VariantesMenu} (LSP, VF-89), exécuté contre la doublure {@link BottinMenuFixe} et contre l'adaptateur sur
 * PostgreSQL (port publié {@code recette.VariantesServies}) : seuls les gabarits actifs sont rendus, et une variante n'est prévue
 * que si chaque denrée choisie est la denrée prévue ou un substitut déclaré à ce rang.
 */
public interface VariantesMenuContrat {

    /**
     * Tenant ; un gabarit actif dont l'ingrédient de rang 1 ({@code prevue}) est remplaçable par {@code substitut} ; un mets actif sans
     * substitut ; une recette sans version active.
     */
    record JeuVariantes(LocataireId locataire, RecetteId gabarit, UUID prevue, UUID substitut, RecetteId sansSubstitut,
                        RecetteId sansVersionActive) {
    }

    VariantesMenu variantes();

    JeuVariantes jeuVariantes();

    @Test
    default void doitRendreLeSeulGabaritActifAvecSaComposanteSubstituable() {
        // Arrange
        JeuVariantes jeu = jeuVariantes();

        // Act
        Map<RecetteId, GabaritMetsVue> gabarits = variantes().gabarits(jeu.locataire(),
                Set.of(jeu.gabarit(), jeu.sansSubstitut(), jeu.sansVersionActive()));

        // Assert
        assertThat(gabarits).containsOnlyKeys(jeu.gabarit());
        assertThat(gabarits.get(jeu.gabarit()).composantes()).singleElement().satisfies(composante -> {
            assertThat(composante.rang()).isEqualTo(1);
            assertThat(composante.prevue().id()).isEqualTo(jeu.prevue());
            assertThat(composante.substituts()).extracting(GabaritMetsVue.Denree::id).contains(jeu.substitut());
        });
    }

    @Test
    default void doitNeRendreAucunGabaritSansMetsDemande() {
        // Act
        Map<RecetteId, GabaritMetsVue> gabarits = variantes().gabarits(jeuVariantes().locataire(), Set.of());

        // Assert
        assertThat(gabarits).isEmpty();
    }

    @Test
    default void doitAdmettreLeSubstitut() {
        // Arrange
        JeuVariantes jeu = jeuVariantes();

        // Act
        Set<RecetteId> substitut = variantes().nonPrevues(jeu.locataire(), Map.of(jeu.gabarit(), variante(1, jeu.substitut())));

        // Assert
        assertThat(substitut).isEmpty();
    }

    @Test
    default void doitAdmettreLaDenreePrevue() {
        // Arrange
        JeuVariantes jeu = jeuVariantes();

        // Act
        Set<RecetteId> prevue = variantes().nonPrevues(jeu.locataire(), Map.of(jeu.gabarit(), variante(1, jeu.prevue())));

        // Assert
        assertThat(prevue).isEmpty();
    }

    @Test
    default void doitNommerLaVarianteDUneDenreeQueLaVersionActiveNePrevoitPas() {
        // Arrange
        JeuVariantes jeu = jeuVariantes();

        // Act
        Set<RecetteId> autreDenree = variantes().nonPrevues(jeu.locataire(), Map.of(jeu.gabarit(), variante(1, UUID.randomUUID())));

        // Assert
        assertThat(autreDenree).containsExactly(jeu.gabarit());
    }

    @Test
    default void doitNommerLaVarianteDUnRangQueLaVersionActiveNePrevoitPas() {
        // Arrange
        JeuVariantes jeu = jeuVariantes();

        // Act
        Set<RecetteId> autreRang = variantes().nonPrevues(jeu.locataire(), Map.of(jeu.gabarit(), variante(2, jeu.substitut())));

        // Assert
        assertThat(autreRang).containsExactly(jeu.gabarit());
    }

    @Test
    default void doitNommerLaVarianteDUnMetsSansSubstitutOuSansVersionActive() {
        // Arrange
        JeuVariantes jeu = jeuVariantes();

        // Act
        Set<RecetteId> nonPrevues = variantes().nonPrevues(jeu.locataire(), Map.of(jeu.sansSubstitut(), variante(1, jeu.substitut()),
                jeu.sansVersionActive(), variante(1, jeu.substitut())));

        // Assert
        assertThat(nonPrevues).containsExactlyInAnyOrder(jeu.sansSubstitut(), jeu.sansVersionActive());
    }

    @Test
    default void doitNeRienNommerSansVarianteDemandee() {
        // Act
        Set<RecetteId> nonPrevues = variantes().nonPrevues(jeuVariantes().locataire(), Map.of());

        // Assert
        assertThat(nonPrevues).isEmpty();
    }

    private static VarianteServie variante(int rang, UUID denree) {
        return new VarianteServie(new TreeMap<>(Map.of(rang, denree)));
    }
}
