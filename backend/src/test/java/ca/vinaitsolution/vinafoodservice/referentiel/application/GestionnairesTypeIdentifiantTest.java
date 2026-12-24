package ca.vinaitsolution.vinafoodservice.referentiel.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.ActiverTypeIdentifiantCommande;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.CreerTypeIdentifiantCommande;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.DesactiverTypeIdentifiantCommande;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.gestionnaire.ActiverTypeIdentifiantGestionnaire;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.gestionnaire.CreerTypeIdentifiantGestionnaire;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.gestionnaire.DesactiverTypeIdentifiantGestionnaire;
import ca.vinaitsolution.vinafoodservice.referentiel.application.validator.CreerTypeIdentifiantValidator;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.TypeIdentifiant;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception.TypeIdentifiantIntrouvable;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.politique.PolitiquesValidationIdentifiant;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.TypeIdentifiantId;
import ca.vinaitsolution.vinafoodservice.referentiel.doublure.TypeIdentifiantRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.referentiel.doublure.TypesIdentifiantFabrique;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class GestionnairesTypeIdentifiantTest {

    private static final UUID GENERE = UUID.fromString("aaaaaaaa-0000-4000-8000-000000000001");
    private final LocataireId locataire = TypesIdentifiantFabrique.nouveauLocataire();
    private final TypeIdentifiantRepositoryMemoire types = new TypeIdentifiantRepositoryMemoire();

    @Test
    void doitCreerUnTypeAvecUnIdentifiantGenere() {
        // Arrange
        CreerTypeIdentifiantGestionnaire creation = new CreerTypeIdentifiantGestionnaire(
                new CreerTypeIdentifiantValidator(PolitiquesValidationIdentifiant.disponibles()), types, () -> GENERE);
        CreerTypeIdentifiantCommande commande = new CreerTypeIdentifiantCommande(locataire, "NAS",
                Map.of("fr-CA", "NAS"), "LOCATAIRE", "LUHN", Optional.empty(), "ELEVEE", Optional.of(3), true, true);

        // Act
        TypeIdentifiantId id = creation.traiter(commande);

        // Assert
        assertThat(id.valeur()).isEqualTo(GENERE);
        assertThat(types.charger(locataire, id)).get().extracting(type -> type.activation().estActif()).isEqualTo(false);
    }

    @Test
    void doitActiverUnTypeSensibleAvecJustification() {
        // Arrange
        TypeIdentifiant nas = TypesIdentifiantFabrique.type(locataire, TypesIdentifiantFabrique.nas());
        types.ajouter(nas);
        ActiverTypeIdentifiantGestionnaire activation = new ActiverTypeIdentifiantGestionnaire(types);

        // Act
        activation.traiter(new ActiverTypeIdentifiantCommande(locataire, nas.id(),
                Optional.of("Exigé par le programme provincial X")));

        // Assert
        assertThat(types.charger(locataire, nas.id())).get().extracting(type -> type.activation().estActif())
                .isEqualTo(true);
    }

    @Test
    void doitPropagerLeRefusDActivationSansJustification() {
        // Arrange
        TypeIdentifiant nas = TypesIdentifiantFabrique.type(locataire, TypesIdentifiantFabrique.nas());
        types.ajouter(nas);
        ActiverTypeIdentifiantGestionnaire activation = new ActiverTypeIdentifiantGestionnaire(types);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> activation.traiter(
                new ActiverTypeIdentifiantCommande(locataire, nas.id(), Optional.empty())));
    }

    @Test
    void doitRepondreIntrouvablePourActiverUnTypeInconnu() {
        // Arrange
        ActiverTypeIdentifiantGestionnaire activation = new ActiverTypeIdentifiantGestionnaire(types);
        TypeIdentifiantId inconnu = new TypeIdentifiantId(UUID.randomUUID());

        // Act & Assert
        assertThatExceptionOfType(TypeIdentifiantIntrouvable.class).isThrownBy(() -> activation.traiter(
                new ActiverTypeIdentifiantCommande(locataire, inconnu, Optional.empty())));
    }

    @Test
    void doitDesactiverUnType() {
        // Arrange
        TypeIdentifiant matricule = TypesIdentifiantFabrique.type(locataire, TypesIdentifiantFabrique.matricule());
        types.ajouter(matricule);
        DesactiverTypeIdentifiantGestionnaire desactivation = new DesactiverTypeIdentifiantGestionnaire(types);

        // Act
        desactivation.traiter(new DesactiverTypeIdentifiantCommande(locataire, matricule.id()));

        // Assert
        assertThat(types.charger(locataire, matricule.id())).get().extracting(type -> type.activation().estActif())
                .isEqualTo(false);
    }

    @Test
    void doitRepondreIntrouvablePourDesactiverUnTypeInconnu() {
        // Arrange
        DesactiverTypeIdentifiantGestionnaire desactivation = new DesactiverTypeIdentifiantGestionnaire(types);
        TypeIdentifiantId inconnu = new TypeIdentifiantId(UUID.randomUUID());

        // Act & Assert
        assertThatExceptionOfType(TypeIdentifiantIntrouvable.class).isThrownBy(() -> desactivation.traiter(
                new DesactiverTypeIdentifiantCommande(locataire, inconnu)));
    }
}
