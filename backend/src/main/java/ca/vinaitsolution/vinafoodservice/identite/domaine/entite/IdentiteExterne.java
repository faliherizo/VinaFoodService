package ca.vinaitsolution.vinafoodservice.identite.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.IdentiteExterneId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.ReferenceExterne;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;

import java.util.Objects;

/** Rattachement d'une identité externe à un compte ; un compte peut en avoir plusieurs, une identité n'a qu'un compte (ADR 0036). */
public record IdentiteExterne(IdentiteExterneId id, LocataireId locataire, UtilisateurId utilisateur, ReferenceExterne reference) {

    public IdentiteExterne {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(utilisateur, "utilisateur");
        Objects.requireNonNull(reference, "reference");
    }
}
