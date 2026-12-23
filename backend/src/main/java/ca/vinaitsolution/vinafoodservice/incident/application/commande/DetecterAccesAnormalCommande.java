package ca.vinaitsolution.vinafoodservice.incident.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.ActiviteAccesConsignee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;

/** Une activité surveillée de ce sujet vient d'être consignée : vérifier si la règle de son genre est dépassée (ADR 0196). */
public record DetecterAccesAnormalCommande(LocataireId locataire, String sujet, ActiviteAccesConsignee.Genre genre) {

    public DetecterAccesAnormalCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(sujet, "sujet");
        Objects.requireNonNull(genre, "genre");
    }
}
