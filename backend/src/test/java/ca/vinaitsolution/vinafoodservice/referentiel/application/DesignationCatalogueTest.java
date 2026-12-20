package ca.vinaitsolution.vinafoodservice.referentiel.application;

import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CatalogueId;
import java.util.stream.Stream;
import org.junit.jupiter.params.provider.MethodSource;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.DesignerCatalogueCommande;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.gestionnaire.DesignerCatalogueGestionnaire;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.Catalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.DesignationCatalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.RoleCatalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.doublure.CatalogueFabrique;
import ca.vinaitsolution.vinafoodservice.referentiel.doublure.CataloguesMemoire;
import ca.vinaitsolution.vinafoodservice.referentiel.doublure.DesignationsMemoire;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

/** Désignation du catalogue d'un rôle par le tenant (ST-13 bis), journalisée comme configuration. */
class DesignationCatalogueTest {

    private static final RoleCatalogue SEXE = new RoleCatalogue("recette.allergene");

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final DesignationsMemoire designations = new DesignationsMemoire();
    private final CataloguesMemoire catalogues = new CataloguesMemoire();
    private final DesignerCatalogueGestionnaire designation = new DesignerCatalogueGestionnaire(designations, catalogues);
    private Catalogue sexes;

    @BeforeEach
    void configurer() {
        sexes = CatalogueFabrique.catalogue(locataire, "sexe");
        catalogues.ajouter(sexes);
    }

    @Test
    void doitDesignerUnCatalogueDuTenant() {
        // Act
        designation.traiter(new DesignerCatalogueCommande(locataire, "recette.allergene", Optional.of(sexes.id().valeur())));

        // Assert
        assertThat(designations.charger(locataire, SEXE)).contains(new DesignationCatalogue(locataire, SEXE, sexes.id()));
    }

    @Test
    void doitRetirerLaDesignation() {
        // Arrange
        designation.traiter(new DesignerCatalogueCommande(locataire, "recette.allergene", Optional.of(sexes.id().valeur())));

        // Act
        designation.traiter(new DesignerCatalogueCommande(locataire, "recette.allergene", Optional.empty()));

        // Assert
        assertThat(designations.charger(locataire, SEXE)).isEmpty();
    }

    @Test
    void doitRefuserUnCatalogueInconnu() {
        // Act
        List<ErreurChamp> erreurs = erreurs(() -> designation.traiter(new DesignerCatalogueCommande(locataire, "recette.allergene",
                Optional.of(UUID.randomUUID()))));

        // Assert
        assertThat(erreurs).containsExactly(new ErreurChamp("catalogueId", "referentiel.designation.catalogue-inconnu"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"sexe", "Recette.Allergene", "recette.", "a.b"})
    void doitRefuserUnRoleMalForme(String role) {
        // Act
        List<ErreurChamp> erreurs = erreurs(() -> new RoleCatalogue(role));

        // Assert
        assertThat(erreurs).containsExactly(new ErreurChamp("role", "referentiel.designation.role-invalide"));
    }

    @Test
    void doitRefuserUnRoleAbsent() {
        // Act
        List<ErreurChamp> erreurs = erreurs(() -> new RoleCatalogue(null));

        // Assert
        assertThat(erreurs).containsExactly(new ErreurChamp("role", "referentiel.designation.role-invalide"));
    }

    static Stream<ThrowingCallable> designationsIncompletes() {
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        CatalogueId catalogue = new CatalogueId(UUID.randomUUID());
        return Stream.of(() -> new DesignationCatalogue(null, SEXE, catalogue), () -> new DesignationCatalogue(locataire, null, catalogue),
                () -> new DesignationCatalogue(locataire, SEXE, null));
    }

    @ParameterizedTest
    @MethodSource("designationsIncompletes")
    void doitExigerChaqueElementDeLaDesignation(ThrowingCallable creation) {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(creation);
    }

    private static List<ErreurChamp> erreurs(ThrowingCallable action) {
        return catchThrowableOfType(ValidationEchouee.class, action).erreurs();
    }
}
