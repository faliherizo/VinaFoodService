package ca.vinaitsolution.vinafoodservice.locataire.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.ModulesLocataireLecture;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.ModulesLocataire;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.ModulesLocataireRepository;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.CodeModule;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Contrat des modules désactivés d'un tenant, exécuté contre la doublure et contre PostgreSQL (LSP). */
public interface ModulesLocataireContrat {

    ModulesLocataireRepository modules();

    ModulesLocataireLecture lecture();

    /** Tenant inscrit au registre, tous modules actifs. */
    LocataireId tenantInscrit();

    @Test
    default void doitRendreLesModulesInactifsParDefautPourUnTenantInscrit() {
        // Act
        LocataireId locataire = tenantInscrit();

        // Assert
        assertThat(modules().charger(locataire)).contains(new ModulesLocataire(locataire, Set.of(new CodeModule("microbiologie"))));
        assertThat(lecture().inactifs(locataire)).contains(Set.of("microbiologie"));
    }

    @Test
    default void doitConserverPuisRetirerLesModulesDesactives() {
        // Arrange
        LocataireId locataire = tenantInscrit();
        modules().enregistrer(new ModulesLocataire(locataire, Set.of(new CodeModule("alerte"), new CodeModule("eclosion"))));

        // Act
        modules().enregistrer(new ModulesLocataire(locataire, Set.of(new CodeModule("eclosion"))));

        // Assert
        assertThat(lecture().inactifs(locataire)).contains(Set.of("eclosion"));
        assertThat(modules().charger(locataire)).get().satisfies(lus -> assertThat(lus.estActif(new CodeModule("alerte"))).isTrue());
    }

    @Test
    default void doitIgnorerUnTenantNonInscrit() {
        // Arrange
        LocataireId inconnu = new LocataireId(UUID.randomUUID());

        // Act
        modules().enregistrer(new ModulesLocataire(inconnu, Set.of(new CodeModule("alerte"))));

        // Assert
        assertThat(modules().charger(inconnu)).isEmpty();
        assertThat(lecture().inactifs(inconnu)).isEmpty();
    }
}
