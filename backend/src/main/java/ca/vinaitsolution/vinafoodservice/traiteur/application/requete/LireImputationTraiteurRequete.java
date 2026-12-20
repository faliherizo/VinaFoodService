package ca.vinaitsolution.vinafoodservice.traiteur.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;

/** Lecture des paramètres d'imputation des services de traiteur du tenant (ADR 0176). */
public record LireImputationTraiteurRequete(LocataireId locataire) {

    public LireImputationTraiteurRequete {
        Objects.requireNonNull(locataire, "locataire");
    }
}
