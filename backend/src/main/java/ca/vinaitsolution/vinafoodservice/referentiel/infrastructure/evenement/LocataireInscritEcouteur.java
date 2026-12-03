package ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.evenement;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.evenement.LocataireInscrit;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.AppliquerGabaritCommande;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.gestionnaire.AppliquerGabaritGestionnaire;
import ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.proprietes.ProprietesGabarit;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** Un tenant inscrit reçoit le gabarit configuré dans la transaction de son inscription (VF-00b, CA-3) ; l'acteur est l'opératrice. */
@Component
public class LocataireInscritEcouteur {

    private final AppliquerGabaritGestionnaire application;
    private final ProprietesGabarit proprietes;
    private final ContexteUtilisateur utilisateur;

    public LocataireInscritEcouteur(AppliquerGabaritGestionnaire application, ProprietesGabarit proprietes, ContexteUtilisateur utilisateur) {
        this.application = application;
        this.proprietes = proprietes;
        this.utilisateur = utilisateur;
    }

    @EventListener
    public void appliquer(LocataireInscrit evenement) {
        application.traiter(new AppliquerGabaritCommande(evenement.locataire(), proprietes.gabarit(), utilisateur.acteur()));
    }
}
