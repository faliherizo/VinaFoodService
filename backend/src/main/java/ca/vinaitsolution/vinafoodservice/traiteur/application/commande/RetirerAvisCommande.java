package ca.vinaitsolution.vinafoodservice.traiteur.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.DemandeId;

import java.util.Objects;

/** Retrait, par le résident, de l'adresse où il est avisé de l'état de sa demande (ADR 0171). */
public record RetirerAvisCommande(LocataireId locataire, Acteur demandeur, DemandeId demande) {

    public RetirerAvisCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(demandeur, "demandeur");
        Objects.requireNonNull(demande, "demande");
    }
}
