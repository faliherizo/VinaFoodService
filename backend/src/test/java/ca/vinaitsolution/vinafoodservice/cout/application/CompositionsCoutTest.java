package ca.vinaitsolution.vinafoodservice.cout.application;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.port.CompositionsCout;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.CompositionVue;
import ca.vinaitsolution.vinafoodservice.cout.domaine.exception.BottinTropVaste;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Recettes nommées retrouvées dans le bottin publié, page après page et sans dépasser la borne (VF-08, ADR 0121). */
class CompositionsCoutTest {

    private static final LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());

    @Test
    void doitParcourirLesPagesJusquATrouverToutesLesRecettes() {
        // Arrange
        List<CompositionVue> bottin = IntStream.range(0, 150).mapToObj(rang -> composition("Recette " + rang)).toList();
        CompositionsCout compositions = (locataire, type, pagination) -> new Page<>(
                bottin.stream().skip(pagination.decalage()).limit(pagination.taille()).toList(), pagination.page(), pagination.taille(),
                bottin.size());
        UUID premiere = bottin.getFirst().recetteId();
        UUID derniere = bottin.getLast().recetteId();

        // Act
        List<CompositionVue> trouvees = compositions.desRecettes(LOCATAIRE, Set.of(premiere, derniere, UUID.randomUUID()));

        // Assert
        assertThat(trouvees).extracting(CompositionVue::recetteId).containsExactly(premiere, derniere);
    }

    @Test
    void doitRefuserDeParcourirAuDelaDeLaBorne() {
        // Arrange
        CompositionsCout immense = (locataire, type, pagination) -> new Page<>(List.of(), pagination.page(), pagination.taille(), 1_000_000);
        Set<UUID> cherchees = Set.of(UUID.randomUUID());

        // Act & Assert
        assertThatExceptionOfType(BottinTropVaste.class).isThrownBy(() -> immense.desRecettes(LOCATAIRE, cherchees))
                .extracting(BottinTropVaste::code).isEqualTo(BottinTropVaste.CODE);
    }

    private static CompositionVue composition(String nom) {
        return new CompositionVue(UUID.randomUUID(), nom, UUID.randomUUID(), 1, 10, List.of());
    }
}
