package ca.vinaitsolution.vinafoodservice.pilotage.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;
import java.util.Optional;

/** Denrées dont le nom ou le code contient le texte, pour un niveau critique (2 à 100 caractères). */
public record RechercherDenreesAlertesRequete(LocataireId locataire, Optional<String> texte) {

    public RechercherDenreesAlertesRequete {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(texte, "texte");
    }
}
