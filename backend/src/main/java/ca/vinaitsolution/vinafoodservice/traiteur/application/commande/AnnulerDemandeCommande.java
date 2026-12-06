package ca.vinaitsolution.vinafoodservice.traiteur.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.DemandeId;

import java.util.Objects;

/** Annulation, par le résident, de sa demande. */
public record AnnulerDemandeCommande(LocataireId locataire, Acteur demandeur, DemandeId demande) {

    public AnnulerDemandeCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(demandeur, "demandeur");
        Objects.requireNonNull(demande, "demande");
    }
}
