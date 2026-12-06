package ca.vinaitsolution.vinafoodservice.recette.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.doublure.CoutJeuEssai;
import ca.vinaitsolution.vinafoodservice.recette.application.port.CompositionsEnVigueur;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.CompositionRecetteVue;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** Compositions des versions en vigueur à un instant (VF-24) : activée avant l'instant, non remplacée ; demande bornée à 500. */
class CompositionsEnVigueurAdaptateurTest extends IntegrationPostgres {

    private static final Instant ACTIVATION = Instant.parse("2026-06-01T12:00:00Z");

    @Autowired
    private CompositionsEnVigueur compositions;

    private CoutJeuEssai jeu;
    private LocataireId locataire;

    @BeforeEach
    void preparer() {
        jeu = new CoutJeuEssai(proprietaire()).preparer();
        locataire = new LocataireId(jeu.locataire);
        proprietaire().sql("UPDATE recette.version_recette SET activee_le = :instant WHERE locataire_id = :t AND etat = 'ACTIVE'")
                .param("instant", java.sql.Timestamp.from(ACTIVATION)).param("t", jeu.locataire).update();
    }

    @Test
    void doitRendreLaVersionEnVigueurALInstantTrieeParNom() {
        // Act
        List<CompositionRecetteVue> lues = compositions.aLInstant(locataire, Set.of(jeu.saute, jeu.pouletCreme, jeu.crepes),
                ACTIVATION.plusSeconds(60));

        // Assert
        assertThat(lues).extracting(CompositionRecetteVue::nom).containsExactly("Poulet à la crème", "Sauté");
        assertThat(lues.getFirst().lignes()).hasSize(3);
        assertThat(lues.getFirst().portionsBase()).isEqualTo(10);
    }

    @Test
    void doitIgnorerUneVersionPasEncoreActiveeOuDUnAutreTenant() {
        // Act
        List<CompositionRecetteVue> avant = compositions.aLInstant(locataire, Set.of(jeu.saute), ACTIVATION);

        // Assert
        assertThat(avant).isEmpty();
        assertThat(compositions.aLInstant(new LocataireId(UUID.randomUUID()), Set.of(jeu.saute), ACTIVATION.plusSeconds(60))).isEmpty();
        assertThat(compositions.aLInstant(locataire, Set.of(), ACTIVATION)).isEmpty();
    }

    @Test
    void doitRefuserUneDemandeAuDelaDeLaBorne() {
        // Arrange
        Set<UUID> recettes = IntStream.range(0, CompositionsEnVigueur.RECETTES_MAX + 1).mapToObj(rang -> UUID.randomUUID())
                .collect(Collectors.toSet());

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> compositions.aLInstant(locataire, recettes, ACTIVATION));
    }
}
