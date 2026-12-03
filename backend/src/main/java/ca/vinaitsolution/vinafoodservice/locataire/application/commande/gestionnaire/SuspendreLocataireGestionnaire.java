package ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.locataire.application.commande.SuspendreLocataireCommande;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.Locataire;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.LocataireIntrouvable;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.LocataireRepository;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.MotifSuspension;

/** Suspend un tenant (MT-01, CA-3, CA-7) : ses utilisateurs sont refusés dès la requête suivante, ses données restent. */
public class SuspendreLocataireGestionnaire {

    private final LocataireRepository locataires;

    public SuspendreLocataireGestionnaire(LocataireRepository locataires) {
        this.locataires = locataires;
    }

    public void traiter(SuspendreLocataireCommande commande) {
        MotifSuspension motif = new MotifSuspension(commande.motif());
        Locataire locataire = locataires.charger(commande.locataire()).orElseThrow(LocataireIntrouvable::new);
        locataire.suspendre(motif);
        locataires.mettreAJour(locataire);
    }
}
