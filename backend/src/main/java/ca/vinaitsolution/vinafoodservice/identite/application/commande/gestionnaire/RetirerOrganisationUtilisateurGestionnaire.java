package ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.RetirerOrganisationUtilisateurCommande;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.UtilisateurIntrouvable;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.AppartenanceOrganisationRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.UtilisateurRepository;

/**
 * Détache un utilisateur de son organisation partenaire : il relève de nouveau du donneur d'ordre (VF-01c). La demande est
 * consignée même s'il n'était rattaché à aucune : le journal trace l'intention de l'administratrice, l'effet est idempotent.
 */
public class RetirerOrganisationUtilisateurGestionnaire {

    private final UtilisateurRepository utilisateurs;
    private final AppartenanceOrganisationRepository appartenances;

    public RetirerOrganisationUtilisateurGestionnaire(UtilisateurRepository utilisateurs,
                                                      AppartenanceOrganisationRepository appartenances) {
        this.utilisateurs = utilisateurs;
        this.appartenances = appartenances;
    }

    @ModificationConfiguration(domaine = "identite.appartenance.retirer", objet = "utilisateur")
    public void traiter(RetirerOrganisationUtilisateurCommande commande) {
        utilisateurs.charger(commande.locataire(), commande.utilisateur()).orElseThrow(UtilisateurIntrouvable::new);
        appartenances.retirer(commande.locataire(), commande.utilisateur());
    }
}
