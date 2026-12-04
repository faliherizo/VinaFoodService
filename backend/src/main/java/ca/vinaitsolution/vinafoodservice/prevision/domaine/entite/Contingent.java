package ca.vinaitsolution.vinafoodservice.prevision.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.ContingentId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.Effectif;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.NomContingent;

import java.util.Objects;

/** Groupe de travailleurs nourris ensemble (VF-07a) : jamais une personne, aucun renseignement personnel. */
public record Contingent(ContingentId id, LocataireId locataire, NomContingent nom, Effectif effectif) {

    public Contingent {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(nom, "nom");
        Objects.requireNonNull(effectif, "effectif");
    }
}
