package ca.vinaitsolution.vinafoodservice.traiteur.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.AnnulerDemandeCommande;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.entite.DemandeTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.exception.DemandeIntrouvable;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.port.DemandeTraiteurRepository;

/** Le résident annule sa demande tant qu'elle n'est ni refusée ni servie ; celle d'une autre personne est inconnue (404). */
public class AnnulerDemandeGestionnaire {

    private final DemandeTraiteurRepository demandes;
    private final Horloge horloge;

    public AnnulerDemandeGestionnaire(DemandeTraiteurRepository demandes, Horloge horloge) {
        this.demandes = demandes;
        this.horloge = horloge;
    }

    public void traiter(AnnulerDemandeCommande commande) {
        DemandeTraiteur demande = demandes.charger(commande.locataire(), commande.demande())
                .filter(lue -> lue.estDemandeePar(commande.demandeur())).orElseThrow(DemandeIntrouvable::new);
        demande.annuler(horloge.maintenant());
        demandes.enregistrer(demande);
    }
}
