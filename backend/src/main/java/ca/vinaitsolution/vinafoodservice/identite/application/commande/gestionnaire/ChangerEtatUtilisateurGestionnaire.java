package ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PlafondLicences;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.DesactiverUtilisateurCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.ReactiverUtilisateurCommande;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.UtilisateurIntrouvable;
import ca.vinaitsolution.vinafoodservice.identite.domaine.politique.PolitiqueLicences;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.UtilisateurRepository;

/**
 * Désactive (aucune permission dès la requête suivante, CA-4) ou réactive un utilisateur du tenant ; la réactivation reprend une
 * licence et respecte le plafond de l'offre (MT-10 b, règle 5).
 */
public class ChangerEtatUtilisateurGestionnaire {

    private final UtilisateurRepository utilisateurs;
    private final PlafondLicences plafond;

    public ChangerEtatUtilisateurGestionnaire(UtilisateurRepository utilisateurs, PlafondLicences plafond) {
        this.utilisateurs = utilisateurs;
        this.plafond = plafond;
    }

    @ModificationConfiguration(domaine = "identite.utilisateur.desactiver", objet = "utilisateur")
    public void traiter(DesactiverUtilisateurCommande commande) {
        Utilisateur utilisateur = utilisateurs.charger(commande.locataire(), commande.utilisateur())
                .orElseThrow(UtilisateurIntrouvable::new);
        utilisateur.desactiver();
        utilisateurs.mettreAJour(utilisateur);
    }

    @ModificationConfiguration(domaine = "identite.utilisateur.reactiver", objet = "utilisateur")
    public void traiter(ReactiverUtilisateurCommande commande) {
        Utilisateur utilisateur = utilisateurs.charger(commande.locataire(), commande.utilisateur())
                .orElseThrow(UtilisateurIntrouvable::new);
        utilisateur.reactiver();
        PolitiqueLicences.verifierPlace(plafond.plafond(commande.locataire()), utilisateurs.compterActifs(commande.locataire()));
        utilisateurs.mettreAJour(utilisateur);
    }
}
