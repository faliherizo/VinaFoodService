package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.port.RolesActeurs;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** Contrat des rôles des auteurs (EF-62, EF-63), joué contre la doublure en mémoire et contre l'adaptateur PostgreSQL. */
public interface RolesActeursContrat {

    RolesActeurs roles();

    /** Inscrit la personne au tenant avec ces rôles (un rôle peut lui être attribué deux fois, à deux portées). */
    void attribuer(LocataireId locataire, String sujet, List<String> roles);

    @Test
    default void doitRendreLesRolesDeChaquePersonneTriesSansDoublon() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        attribuer(locataire, "chef", List.of("Chef de cuisine", "Commis", "Chef de cuisine"));
        attribuer(locataire, "gerant", List.of("Gérant"));
        attribuer(locataire, "sans-role", List.of());

        // Act
        Map<Acteur, List<String>> roles = roles().roles(locataire, Set.of(new Acteur("chef"), new Acteur("sans-role"),
                new Acteur("inconnu")));

        // Assert
        assertThat(roles).containsExactly(Map.entry(new Acteur("chef"), List.of("Chef de cuisine", "Commis")));
    }

    @Test
    default void doitIsolerLesTenantsEtNeRienLireSansPersonne() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        attribuer(new LocataireId(UUID.randomUUID()), "chef", List.of("Chef de cuisine"));

        // Act
        Map<Acteur, List<String>> roles = roles().roles(locataire, Set.of(new Acteur("chef")));

        // Assert
        assertThat(roles).isEmpty();
        assertThat(roles().roles(locataire, Set.of())).isEmpty();
    }

    @Test
    default void doitRefuserUneLectureTropVaste() {
        // Arrange
        Set<Acteur> foule = IntStream.rangeClosed(0, RolesActeurs.ACTEURS_MAX).mapToObj(rang -> new Acteur("p" + rang))
                .collect(Collectors.toSet());

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> roles().roles(new LocataireId(UUID.randomUUID()), foule))
                .withMessageContaining("au plus " + RolesActeurs.ACTEURS_MAX);
    }
}
