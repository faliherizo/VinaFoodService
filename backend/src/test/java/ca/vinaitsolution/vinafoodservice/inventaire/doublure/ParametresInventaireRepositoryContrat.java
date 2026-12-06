package ca.vinaitsolution.vinafoodservice.inventaire.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.InventaireFabrique;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.ParametresInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.ParametresInventaireRepository;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SeuilEcart;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Contrat des paramètres d'inventaire, exécuté contre la doublure et contre PostgreSQL (LSP). */
public interface ParametresInventaireRepositoryContrat {

    ParametresInventaireRepository parametres();

    @Test
    default void doitRendreLesParametresParDefautSansEnregistrement() {
        // Arrange
        LocataireId locataire = InventaireFabrique.locataire();

        // Act
        ParametresInventaire lus = parametres().charger(locataire);

        // Assert
        assertThat(lus).isEqualTo(ParametresInventaire.parDefaut(locataire));
    }

    @Test
    default void doitEnregistrerPuisRemplacerALaVersionLue() {
        // Arrange
        LocataireId locataire = InventaireFabrique.locataire();
        ParametresInventaire premiers = parametres().charger(locataire).remplacer(new SeuilEcart(15), false,
                new Modification(VersionAgregat.INITIALE, InventaireFabrique.CHEF, InventaireFabrique.LE));
        parametres().enregistrer(premiers, VersionAgregat.INITIALE);
        VersionAgregat lue = premiers.revision().version();
        ParametresInventaire seconds = parametres().charger(locataire).remplacer(new SeuilEcart(20), true,
                new Modification(lue, InventaireFabrique.CHEF, InventaireFabrique.LE));

        // Act
        parametres().enregistrer(seconds, lue);

        // Assert
        ParametresInventaire relus = parametres().charger(locataire);
        assertThat(relus.seuil().pourcentage()).isEqualTo(20);
        assertThat(relus.estComptageAveugle()).isTrue();
        assertThat(relus.revision().version()).isEqualTo(seconds.revision().version());
    }

    @Test
    default void doitRefuserUneVersionLueDepassee() {
        // Arrange
        LocataireId locataire = InventaireFabrique.locataire();
        ParametresInventaire premiers = parametres().charger(locataire).remplacer(new SeuilEcart(15), false,
                new Modification(VersionAgregat.INITIALE, InventaireFabrique.CHEF, InventaireFabrique.LE));
        parametres().enregistrer(premiers, VersionAgregat.INITIALE);
        ParametresInventaire perimes = ParametresInventaire.parDefaut(locataire).remplacer(new SeuilEcart(30), true,
                new Modification(VersionAgregat.INITIALE, InventaireFabrique.CHEF, InventaireFabrique.LE));

        // Act & Assert
        assertThatThrownBy(() -> parametres().enregistrer(perimes, VersionAgregat.INITIALE)).isInstanceOf(ModificationConcurrente.class);
    }
}
