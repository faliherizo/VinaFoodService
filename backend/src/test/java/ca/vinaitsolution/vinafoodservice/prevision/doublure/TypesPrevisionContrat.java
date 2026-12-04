package ca.vinaitsolution.vinafoodservice.prevision.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.TypesPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.TypePrevisionVue;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

/** Contrat du port {@link TypesPrevision}, exécuté contre la doublure et contre le module referentiel sur PostgreSQL (LSP). */
public interface TypesPrevisionContrat {

    /** Valeur d'un catalogue désigné : son code, libellé en français par ce même code, et si elle est en vigueur. */
    record Valeur(String code, boolean estEnVigueur) {
    }

    TypesPrevision types();

    /** Désigne pour {@code role}, dans le tenant, un catalogue portant ces valeurs. */
    void designer(LocataireId locataire, String role, List<Valeur> valeurs);

    @Test
    default void doitNeRienRendrePourUnRoleNonDesigne() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());

        // Act
        Optional<List<TypePrevisionVue>> types = types().types(locataire, TypesPrevision.ROLE_REPAS);

        // Assert
        assertThat(types).isEmpty();
    }

    @Test
    default void doitRendreLesValeursDuCatalogueDesigneRetireesComprises() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        designer(locataire, TypesPrevision.ROLE_REPAS, List.of(new Valeur("DINER", true), new Valeur("COLLATION", false)));

        // Act
        Optional<List<TypePrevisionVue>> types = types().types(locataire, TypesPrevision.ROLE_REPAS);

        // Assert
        assertThat(types).get().asList().extracting("code", "estEnVigueur")
                .containsExactlyInAnyOrder(tuple("DINER", true), tuple("COLLATION", false));
    }

    @Test
    default void doitNeRendreQueLeCatalogueDuRoleDemande() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        designer(locataire, TypesPrevision.ROLE_TRAVAUX, List.of(new Valeur("ARRET", true)));

        // Act
        Optional<List<TypePrevisionVue>> types = types().types(locataire, TypesPrevision.ROLE_EVENEMENT);

        // Assert
        assertThat(types).isEmpty();
    }

    @Test
    default void doitNeRienRendreDuCatalogueDUnAutreTenant() {
        // Arrange
        designer(new LocataireId(UUID.randomUUID()), TypesPrevision.ROLE_REPAS, List.of(new Valeur("DINER", true)));

        // Act
        Optional<List<TypePrevisionVue>> types = types().types(new LocataireId(UUID.randomUUID()), TypesPrevision.ROLE_REPAS);

        // Assert
        assertThat(types).isEmpty();
    }
}
