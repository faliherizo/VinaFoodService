package ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.Activation;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.DefinitionTypeIdentifiant;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.Justification;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.TypeIdentifiantId;

import java.util.Objects;
import java.util.Optional;

/**
 * Type d'identifiant d'une personne défini par le tenant (ADR 0006). Invariant : un type de sensibilité élevée naît inactif et ne
 * s'active qu'avec une justification (principe de nécessité).
 */
public final class TypeIdentifiant {

    static final String JUSTIFICATION_REQUISE = "referentiel.type-identifiant.justification-requise";

    private final TypeIdentifiantId id;
    private final LocataireId locataire;
    private final DefinitionTypeIdentifiant definition;
    private Activation activation;

    public TypeIdentifiant(TypeIdentifiantId id, LocataireId locataire, DefinitionTypeIdentifiant definition,
                           Activation activation) {
        this.id = Objects.requireNonNull(id, "id");
        this.locataire = Objects.requireNonNull(locataire, "locataire");
        this.definition = Objects.requireNonNull(definition, "definition");
        this.activation = Objects.requireNonNull(activation, "activation");
    }

    public static TypeIdentifiant creer(TypeIdentifiantId id, LocataireId locataire,
                                        DefinitionTypeIdentifiant definition) {
        boolean actifDesLaCreation = !definition.sensibilite().exigeJustificationActivation();
        return new TypeIdentifiant(id, locataire, definition, new Activation(actifDesLaCreation, Optional.empty()));
    }

    public void activer(Optional<Justification> justification) {
        if (definition.sensibilite().exigeJustificationActivation() && justification.isEmpty()) {
            throw ValidationEchouee.surLeChamp("justification", JUSTIFICATION_REQUISE);
        }
        activation = new Activation(true, justification);
    }

    public void desactiver() {
        activation = new Activation(false, activation.justification());
    }

    public TypeIdentifiantId id() {
        return id;
    }

    public LocataireId locataire() {
        return locataire;
    }

    public DefinitionTypeIdentifiant definition() {
        return definition;
    }

    public Activation activation() {
        return activation;
    }
}
