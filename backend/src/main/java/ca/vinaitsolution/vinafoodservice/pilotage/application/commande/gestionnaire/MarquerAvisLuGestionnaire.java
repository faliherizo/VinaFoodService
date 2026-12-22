package ca.vinaitsolution.vinafoodservice.pilotage.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.MarquerAvisLuCommande;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.evenement.AvisAlerteLu;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.AvisAlerteIntrouvable;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.AvisAlertesRepository;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.LectureAvis;

import java.util.Objects;

/**
 * Marque lu l'un de mes avis d'alertes (VF-50) ; l'avis d'une autre personne est introuvable, un avis déjà lu reste tel quel. Seul
 * le passage de non lu à lu est publié ({@link AvisAlerteLu}) : le compteur de mes autres onglets baisse sans attendre leur
 * relecture (VF-77, ADR 0194), et un marquage répété ne déclenche ni signal ni recompte.
 */
public class MarquerAvisLuGestionnaire {

    private final AvisAlertesRepository avis;
    private final Horloge horloge;
    private final PublicateurEvenements publicateur;

    public MarquerAvisLuGestionnaire(AvisAlertesRepository avis, Horloge horloge, PublicateurEvenements publicateur) {
        this.avis = Objects.requireNonNull(avis, "avis");
        this.horloge = Objects.requireNonNull(horloge, "horloge");
        this.publicateur = Objects.requireNonNull(publicateur, "publicateur");
    }

    /** @throws AvisAlerteIntrouvable si l'avis est inconnu, d'une autre personne ou d'un autre tenant */
    public void traiter(MarquerAvisLuCommande commande) {
        String lecteur = commande.lecteur().sujet();
        LectureAvis lecture = avis.marquerLu(commande.locataire(), commande.avis(), lecteur, horloge.maintenant());
        if (lecture == LectureAvis.INTROUVABLE) {
            throw new AvisAlerteIntrouvable();
        }
        if (lecture == LectureAvis.LU) {
            publicateur.publier(new AvisAlerteLu(commande.locataire(), lecteur));
        }
    }
}
