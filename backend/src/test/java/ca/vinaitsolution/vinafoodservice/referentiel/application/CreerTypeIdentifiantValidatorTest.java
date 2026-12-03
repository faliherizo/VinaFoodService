package ca.vinaitsolution.vinafoodservice.referentiel.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.CreerTypeIdentifiantCommande;
import ca.vinaitsolution.vinafoodservice.referentiel.application.validator.CreerTypeIdentifiantValidator;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.politique.PolitiquesValidationIdentifiant;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.DefinitionTypeIdentifiant;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.PorteeIdentifiant;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.Sensibilite;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CreerTypeIdentifiantValidatorTest {

    private static final LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());
    private final CreerTypeIdentifiantValidator validator = new CreerTypeIdentifiantValidator(
            PolitiquesValidationIdentifiant.disponibles());

    @Test
    void doitConvertirUneDemandeValideEnDefinition() {
        // Arrange
        CreerTypeIdentifiantCommande commande = new CreerTypeIdentifiantCommande(LOCATAIRE, "DOSSIER",
                Map.of("fr-CA", "Numéro de dossier"), "INSTALLATION", "AUCUNE", Optional.empty(), "MODEREE", Optional.of(3),
                true,
                false);

        // Act
        DefinitionTypeIdentifiant definition = validator.valider(commande);

        // Assert
        assertThat(definition.portee()).isEqualTo(PorteeIdentifiant.INSTALLATION);
        assertThat(definition.sensibilite()).isEqualTo(Sensibilite.MODEREE);
        assertThat(definition.estUnique()).isTrue();
    }

    @Test
    void doitRapporterToutesLesErreursDeLaDemandeEnUneFois() {
        // Arrange
        CreerTypeIdentifiantCommande commande = new CreerTypeIdentifiantCommande(LOCATAIRE, "minuscule", Map.of(),
                "PARTOUT", "SCRIPT", Optional.empty(), "SECRET", Optional.of(9), false, false);

        // Act & Assert
        assertThatThrownBy(() -> validator.valider(commande)).isInstanceOf(ValidationEchouee.class)
                .extracting(e -> ((ValidationEchouee) e).erreurs()).asList()
                .extracting(erreur -> ((ErreurChamp) erreur).champ())
                .containsExactlyInAnyOrder("code", "libelles", "portee", "sensibilite", "caracteresVisibles",
                        "algorithmeValidation");
    }

    @Test
    void doitRefuserUnParametreQueLAlgorithmeNAcceptePas() {
        // Arrange
        CreerTypeIdentifiantCommande commande = new CreerTypeIdentifiantCommande(LOCATAIRE, "NAS",
                Map.of("fr-CA", "NAS"), "LOCATAIRE", "LUHN", Optional.of("[0-9]+"), "ELEVEE", Optional.of(3), true, true);

        // Act & Assert
        assertThatThrownBy(() -> validator.valider(commande)).isInstanceOf(ValidationEchouee.class)
                .extracting(e -> ((ValidationEchouee) e).erreurs()).asList()
                .extracting(erreur -> ((ErreurChamp) erreur).champ()).containsExactly("parametreValidation");
    }

    @Test
    void doitRefuserUnAlgorithmeAbsent() {
        // Arrange
        CreerTypeIdentifiantCommande commande = new CreerTypeIdentifiantCommande(LOCATAIRE, "NAS",
                Map.of("fr-CA", "NAS"), "LOCATAIRE", null, Optional.empty(), "ELEVEE", Optional.of(3), true, true);

        // Act & Assert
        assertThatThrownBy(() -> validator.valider(commande)).isInstanceOf(ValidationEchouee.class)
                .extracting(e -> ((ValidationEchouee) e).erreurs()).asList()
                .extracting(erreur -> ((ErreurChamp) erreur).champ()).containsExactly("algorithmeValidation");
    }
}
