package ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.EmettreLienReinitialisationCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.port.EnvoiLienReinitialisation;
import ca.vinaitsolution.vinafoodservice.identite.application.port.GenerateurJetonReinitialisation;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.CompteLocal;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.LienReinitialisation;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.LienReinitialisationRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.JetonReinitialisation;

/**
 * Émet un lien à usage unique et expirant pour un compte local (DV-4.7) : seule l'empreinte du jeton est conservée, le jeton part
 * par courriel ; le lien précédent du compte est remplacé.
 */
public class EmettreLienReinitialisationGestionnaire {

    private final LienReinitialisationRepository liens;
    private final GenerateurJetonReinitialisation generateur;
    private final EnvoiLienReinitialisation envoi;
    private final Horloge horloge;

    public EmettreLienReinitialisationGestionnaire(LienReinitialisationRepository liens, GenerateurJetonReinitialisation generateur,
                                                   EnvoiLienReinitialisation envoi, Horloge horloge) {
        this.liens = liens;
        this.generateur = generateur;
        this.envoi = envoi;
        this.horloge = horloge;
    }

    public void traiter(EmettreLienReinitialisationCommande commande) {
        CompteLocal compte = commande.compte();
        JetonReinitialisation jeton = generateur.nouveau();
        LienReinitialisation lien = LienReinitialisation.emettre(compte, generateur.empreinte(jeton), horloge.maintenant(),
                commande.validite());
        liens.remplacer(lien);
        envoi.envoyer(compte.courriel(), commande.organisation(), jeton, commande.validite());
    }
}
