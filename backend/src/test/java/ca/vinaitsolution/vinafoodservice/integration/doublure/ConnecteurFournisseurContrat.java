package ca.vinaitsolution.vinafoodservice.integration.doublure;

import ca.vinaitsolution.vinafoodservice.integration.application.port.ConnecteurFournisseur;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ListePrixTireeVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.EnvoiBon;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;

/**
 * Contrat du port {@link ConnecteurFournisseur} (VF-28, ADR 0157), exécuté contre chaque stratégie (LSP) : un code de protocole, une
 * liste de prix tirée datée et non vide, un bon accusé, un essai réussi, face à un fournisseur qui répond normalement.
 */
public interface ConnecteurFournisseurContrat {

    ConnecteurFournisseur strategie();

    /** Connecteur réglé pour cette stratégie, face à un fournisseur joignable. */
    Connecteur connecteur();

    @Test
    default void doitPorterUnCodeDeProtocole() {
        // Act
        String code = strategie().protocole().code();

        // Assert
        assertThat(code).isNotBlank();
    }

    @Test
    default void doitTirerUneListeDePrixDateeEtNonVide() {
        // Act
        ListePrixTireeVue liste = strategie().tirerPrix(connecteur());

        // Assert
        assertThat(liste.prix()).isNotEmpty().allSatisfy(prix -> assertThat(prix.codeProduit()).isNotBlank());
    }

    @Test
    default void doitFaireAccuserUnBon() {
        // Arrange
        EnvoiBon envoi = EchangesFabrique.envoi(connecteur().locataire(), connecteur().fournisseur(), UUID.randomUUID());

        // Act & Assert
        assertThatNoException().isThrownBy(() -> strategie().envoyerBon(connecteur(), envoi));
    }

    @Test
    default void doitReussirUnEssaiDeConnexion() {
        // Act & Assert
        assertThatNoException().isThrownBy(() -> strategie().tester(connecteur()));
    }
}
