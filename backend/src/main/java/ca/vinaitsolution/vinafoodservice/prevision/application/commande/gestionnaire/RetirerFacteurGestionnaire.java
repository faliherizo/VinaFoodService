package ca.vinaitsolution.vinafoodservice.prevision.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.prevision.application.commande.RetirerFacteurCommande;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.exception.FacteurIntrouvable;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.FacteurRepository;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.PermissionPrevision;

/** Retire un facteur déclaré (VF-16, CA-4) ; un facteur d'un site hors de la portée d'écriture est introuvable. */
public class RetirerFacteurGestionnaire {

    private final FacteurRepository facteurs;
    private final PorteeUtilisateur portee;

    public RetirerFacteurGestionnaire(FacteurRepository facteurs, PorteeUtilisateur portee) {
        this.facteurs = facteurs;
        this.portee = portee;
    }

    public void traiter(RetirerFacteurCommande commande) {
        facteurs.charger(commande.locataire(), commande.facteur())
                .filter(facteur -> portee.autorise(PermissionPrevision.ECRIRE.code(), facteur.site().valeur().toString()))
                .orElseThrow(FacteurIntrouvable::new);
        facteurs.retirer(commande.locataire(), commande.facteur());
    }
}
