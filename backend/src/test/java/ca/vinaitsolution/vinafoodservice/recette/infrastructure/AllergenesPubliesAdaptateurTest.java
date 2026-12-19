package ca.vinaitsolution.vinafoodservice.recette.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.doublure.CoutJeuEssai;
import ca.vinaitsolution.vinafoodservice.recette.application.port.AllergenesPublies;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.AllergenePublieVue;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.assertj.core.api.Assertions.tuple;

/**
 * Port publié des allergènes calculés sur PostgreSQL réel (VF-42, ADR 0113, 0170) : version active seulement, CONTIENT l'emportant
 * sur TRACES, libellés du catalogue d'allergènes désigné par le tenant, tenant isolé.
 */
class AllergenesPubliesAdaptateurTest extends IntegrationPostgres {

    @Autowired
    private AllergenesPublies allergenes;

    private CoutJeuEssai jeu;
    private LocataireId locataire;
    private final UUID laitier = UUID.randomUUID();
    private final UUID gluten = UUID.randomUUID();

    @BeforeEach
    void preparerLeJeu() {
        jeu = new CoutJeuEssai(proprietaire()).preparer();
        locataire = new LocataireId(jeu.locataire);
        UUID catalogue = UUID.randomUUID();
        proprietaire().sql("INSERT INTO referentiel.catalogue (locataire_id, id, code, libelles) VALUES (:t, :id, 'allergenes', "
                + "'{\"fr-CA\": \"Allergènes\"}'::jsonb)").param("t", jeu.locataire).param("id", catalogue).update();
        valeur(catalogue, new Valeur(laitier, "LAIT", "Lait", "Milk"));
        valeur(catalogue, new Valeur(gluten, "GLUTEN", "Gluten", "Gluten"));
        proprietaire().sql("INSERT INTO referentiel.designation_catalogue (locataire_id, role, catalogue_id) "
                + "VALUES (:t, 'catalogue.allergenes', :c)").param("t", jeu.locataire).param("c", catalogue).update();
        allergene(jeu.lait, laitier, "CONTIENT");
        allergene(jeu.farine, gluten, "TRACES");
    }

    /** Valeur du catalogue des allergènes et ses libellés. */
    private record Valeur(UUID id, String code, String francais, String anglais) {
    }

    private void valeur(UUID catalogue, Valeur valeur) {
        proprietaire().sql("INSERT INTO referentiel.valeur_catalogue (locataire_id, id, catalogue_id, code, libelles, ordre, effet_du) "
                        + "VALUES (:t, :id, :c, :code, jsonb_build_object('fr-CA', :fr, 'en-CA', :en), 1, DATE '2020-01-01')")
                .param("t", jeu.locataire).param("id", valeur.id()).param("c", catalogue).param("code", valeur.code())
                .param("fr", valeur.francais()).param("en", valeur.anglais()).update();
    }

    private void allergene(UUID denree, UUID allergene, String presence) {
        proprietaire().sql("INSERT INTO catalogue.allergene_denree (locataire_id, denree_id, allergene_id, presence) VALUES (:t, :d, :a, :p)")
                .param("t", jeu.locataire).param("d", denree).param("a", allergene).param("p", presence).update();
    }

    @Test
    void doitPublierLesAllergenesCalculesDeLaVersionActiveAvecLeursLibelles() {
        // Act
        Map<UUID, List<AllergenePublieVue>> lus = allergenes.desRecettes(locataire, Set.of(jeu.pouletCreme, jeu.pouding, jeu.crepes));

        // Assert
        assertThat(lus).containsOnlyKeys(jeu.pouletCreme, jeu.pouding);
        assertThat(lus.get(jeu.pouletCreme)).extracting(AllergenePublieVue::allergeneId, AllergenePublieVue::presence)
                .containsExactly(tuple(laitier, "CONTIENT"), tuple(gluten, "TRACES"));
        assertThat(lus.get(jeu.pouding).getFirst().libelles()).containsEntry("fr-CA", "Lait").containsEntry("en-CA", "Milk");
    }

    @Test
    void doitNeRetenirQueLesAllergenesDesIngredientsDeLaRecette() {
        // Act
        Map<UUID, List<AllergenePublieVue>> lus = allergenes.desRecettes(locataire, Set.of(jeu.saute));

        // Assert
        assertThat(lus.get(jeu.saute)).extracting(AllergenePublieVue::allergeneId).containsExactly(laitier);
    }

    @Test
    void doitIsolerLeTenant() {
        // Arrange
        CoutJeuEssai autre = new CoutJeuEssai(proprietaire()).preparer();

        // Act
        Map<UUID, List<AllergenePublieVue>> lus = allergenes.desRecettes(locataire, Set.of(autre.pouletCreme));

        // Assert
        assertThat(lus).isEmpty();
    }

    @Test
    void doitNeRienLireSansRecette() {
        // Act
        Map<UUID, List<AllergenePublieVue>> lus = allergenes.desRecettes(locataire, Set.of());

        // Assert
        assertThat(lus).isEmpty();
    }

    @Test
    void doitRefuserUneDemandeAuDelaDeLaBorne() {
        // Arrange
        Set<UUID> tropDeRecettes = IntStream.rangeClosed(0, AllergenesPublies.RECETTES_MAX).mapToObj(rang -> UUID.randomUUID())
                .collect(Collectors.toCollection(HashSet::new));

        // Act
        Throwable echec = catchThrowable(() -> allergenes.desRecettes(locataire, tropDeRecettes));

        // Assert
        assertThat(echec).isInstanceOf(IllegalArgumentException.class);
    }
}
