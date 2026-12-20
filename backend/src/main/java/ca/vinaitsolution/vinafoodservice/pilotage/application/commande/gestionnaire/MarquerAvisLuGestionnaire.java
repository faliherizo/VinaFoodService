package ca.vinaitsolution.vinafoodservice.pilotage.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.MarquerAvisLuCommande;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.AvisAlerteIntrouvable;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.AvisAlertesRepository;

import java.util.Objects;

/** Marque lu l'un de mes avis d'alertes (VF-50) ; l'avis d'une autre personne est introuvable. */
public class MarquerAvisLuGestionnaire {

    private final AvisAlertesRepository avis;
    private final Horloge horloge;

    public MarquerAvisLuGestionnaire(AvisAlertesRepository avis, Horloge horloge) {
        this.avis = Objects.requireNonNull(avis, "avis");
        this.horloge = Objects.requireNonNull(horloge, "horloge");
    }

    /** @throws AvisAlerteIntrouvable si l'avis est inconnu, d'une autre personne ou d'un autre tenant */
    public void traiter(MarquerAvisLuCommande commande) {
        if (!avis.marquerLu(commande.locataire(), commande.avis(), commande.lecteur().sujet(), horloge.maintenant())) {
            throw new AvisAlerteIntrouvable();
        }
    }
}
