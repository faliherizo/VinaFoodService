package ca.vinaitsolution.vinafoodservice.recette.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.doublure.CoutJeuEssai;
import ca.vinaitsolution.vinafoodservice.recette.application.port.CompositionsRecettes;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.CompositionRecetteVue;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Lecture par identifiants du port publié du bottin sur PostgreSQL réel (VF-08) : seules les recettes du tenant qui ont une version
 * active, triées par nom normalisé puis identifiant, quel que soit le nombre de lots lus.
 */
class CompositionsRecettesAdaptateurTest extends IntegrationPostgres {

    @Autowired
    private CompositionsRecettes compositions;

    private CoutJeuEssai jeu;
    private LocataireId locataire;

    @BeforeEach
    void preparerLeJeu() {
        jeu = new CoutJeuEssai(proprietaire()).preparer();
        locataire = new LocataireId(jeu.locataire);
    }

    @Test
    void doitRendreLesRecettesActivesDemandeesParNomNormalise() {
        // Act
        List<CompositionRecetteVue> lues = compositions.desRecettes(locataire, Set.of(jeu.saute, jeu.pouletCreme, jeu.pouding));

        // Assert
        assertThat(lues).extracting(CompositionRecetteVue::nom).containsExactly("Pouding", "Poulet à la crème", "Sauté");
        assertThat(lues.getLast()).extracting(CompositionRecetteVue::version, CompositionRecetteVue::portionsBase)
                .containsExactly(1, 10);
        assertThat(lues.getLast().lignes()).hasSize(2);
    }

    @Test
    void doitOmettreUneRecetteSansVersionActive() {
        // Act
        List<CompositionRecetteVue> lues = compositions.desRecettes(locataire, Set.of(jeu.crepes, jeu.saute));

        // Assert
        assertThat(lues).extracting(CompositionRecetteVue::id).containsExactly(jeu.saute);
    }

    @Test
    void doitOmettreLaRecetteDUnAutreTenant() {
        // Arrange
        CoutJeuEssai autre = new CoutJeuEssai(proprietaire()).preparer();

        // Act
        List<CompositionRecetteVue> lues = compositions.desRecettes(locataire, Set.of(autre.saute, jeu.pouding));

        // Assert
        assertThat(lues).extracting(CompositionRecetteVue::id).containsExactly(jeu.pouding);
    }

    @Test
    void doitLireUneDemandeDePlusieursLotsSansRienPerdreNiDupliquer() {
        // Arrange
        Set<UUID> demandees = IntStream.range(0, 1_000).mapToObj(rang -> UUID.randomUUID()).collect(Collectors.toCollection(HashSet::new));
        demandees.addAll(Set.of(jeu.saute, jeu.pouding));

        // Act
        List<CompositionRecetteVue> lues = compositions.desRecettes(locataire, demandees);

        // Assert
        assertThat(lues).extracting(CompositionRecetteVue::id).containsExactly(jeu.pouding, jeu.saute);
    }

    @Test
    void doitNeRienRendreSansRecetteDemandee() {
        // Act
        List<CompositionRecetteVue> lues = compositions.desRecettes(locataire, Set.of());

        // Assert
        assertThat(lues).isEmpty();
    }
}
