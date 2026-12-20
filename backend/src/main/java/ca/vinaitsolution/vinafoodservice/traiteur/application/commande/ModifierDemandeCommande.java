package ca.vinaitsolution.vinafoodservice.traiteur.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.DemandeId;

import java.util.Objects;

/**
 * Modification, par le résident, de sa demande encore en examen (ou réponse à une demande de précision) ; l'adresse d'avis
 * est remplacée, ou retirée si aucune n'est saisie (ADR 0171).
 */
public record ModifierDemandeCommande(LocataireId locataire, Acteur demandeur, DemandeId demande, BesoinSaisiCommande besoin,
                                      AvisSaisiCommande avis) {

    public ModifierDemandeCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(demandeur, "demandeur");
        Objects.requireNonNull(demande, "demande");
        Objects.requireNonNull(besoin, "besoin");
        Objects.requireNonNull(avis, "avis");
    }
}
