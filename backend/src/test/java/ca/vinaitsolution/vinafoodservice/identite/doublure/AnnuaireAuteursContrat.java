package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.port.AnnuaireAuteurs;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Contrat du port {@link AnnuaireAuteurs} (EF-03, ADR 0040), exécuté contre la doublure et contre PostgreSQL : le nom d'une
 * personne n'est jamais rendu hors de son tenant (renseignement personnel).
 */
public interface AnnuaireAuteursContrat {

    AnnuaireAuteurs annuaire();

    /** Inscrit un compte de ce sujet et de ce nom affiché dans le tenant. */
    void inscrire(LocataireId locataire, String sujet, String nomAffiche);

    @Test
    default void doitRendreLeNomAfficheDuCompteDuTenant() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        inscrire(locataire, "alice-" + locataire.valeur(), "Dre Alice Tremblay");

        // Act
        Optional<String> nom = annuaire().nomAffiche(locataire, new Acteur("alice-" + locataire.valeur()));

        // Assert
        assertThat(nom).contains("Dre Alice Tremblay");
    }

    @Test
    default void doitNeRienRendrePourUnSujetInconnu() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        inscrire(locataire, "alice-" + locataire.valeur(), "Dre Alice Tremblay");

        // Act
        Optional<String> nom = annuaire().nomAffiche(locataire, new Acteur("inconnu-" + locataire.valeur()));

        // Assert
        assertThat(nom).isEmpty();
    }

    @Test
    default void doitNeRienRendrePourLeMemeSujetInscritDansUnAutreTenant() {
        // Arrange
        LocataireId voisin = new LocataireId(UUID.randomUUID());
        String sujet = "partage-" + voisin.valeur();
        inscrire(voisin, sujet, "Nom du tenant voisin");

        // Act
        Optional<String> nom = annuaire().nomAffiche(new LocataireId(UUID.randomUUID()), new Acteur(sujet));

        // Assert
        assertThat(nom).isEmpty();
    }
}
