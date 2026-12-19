package ca.vinaitsolution.vinafoodservice.traiteur.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.RetirerAvisCommande;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.entite.DemandeTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.exception.DemandeIntrouvable;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.port.DemandeTraiteurRepository;

import java.util.Optional;

/**
 * Le résident retire l'adresse où il est avisé, tant que sa demande n'est pas finale (ADR 0171) ; la demande d'une autre personne est
 * inconnue (404), une demande finale n'en porte plus (409).
 */
public class RetirerAvisGestionnaire {

    private final DemandeTraiteurRepository demandes;

    public RetirerAvisGestionnaire(DemandeTraiteurRepository demandes) {
        this.demandes = demandes;
    }

    public void traiter(RetirerAvisCommande commande) {
        DemandeTraiteur demande = demandes.charger(commande.locataire(), commande.demande())
                .filter(lue -> lue.estDemandeePar(commande.demandeur())).orElseThrow(DemandeIntrouvable::new);
        demande.definirAvis(Optional.empty());
        demandes.enregistrer(demande);
    }
}
