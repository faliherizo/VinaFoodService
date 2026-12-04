package ca.vinaitsolution.vinafoodservice.recette.doublure;

import ca.vinaitsolution.vinafoodservice.recette.application.port.PorteeRecette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.PermissionRecette;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Contrat du port {@link PorteeRecette}, exécuté contre la doublure et contre l'adaptateur (LSP) : une portée sur tout le tenant
 * ouvre chaque permission du bottin ; une portée sans aucun site les ferme toutes (échec fermé).
 */
public interface PorteeRecetteContrat {

    PorteeRecette surToutLeTenant();

    PorteeRecette sansAucunSite();

    @Test
    default void doitOuvrirChaquePermissionSurToutLeTenant() {
        // Act
        List<Boolean> ouvertes = ouvertes(surToutLeTenant());

        // Assert
        assertThat(ouvertes).containsOnly(true);
    }

    @Test
    default void doitFermerChaquePermissionSansAucunSite() {
        // Act
        List<Boolean> ouvertes = ouvertes(sansAucunSite());

        // Assert
        assertThat(ouvertes).containsOnly(false);
    }

    private static List<Boolean> ouvertes(PorteeRecette portee) {
        return Arrays.stream(PermissionRecette.values()).map(portee::estOuverte).toList();
    }
}
