package ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.RetirerOrganisationUtilisateurCommande;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.UtilisateurIntrouvable;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.AppartenanceOrganisationRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.UtilisateurRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.service.SuccessionAppartenances;

/**
 * Met fin au rattachement d'un utilisateur le jour de l'horloge (ADR 0201) : il n'appartient plus à aucune organisation et n'a plus
 * aucun accès dès la requête suivante — il ne relève plus du donneur d'ordre par défaut. La demande est consignée même sans période en
 * cours : le journal trace l'intention de l'administratrice, l'effet est idempotent.
 */
public class RetirerOrganisationUtilisateurGestionnaire {

    private final UtilisateurRepository utilisateurs;
    private final AppartenanceOrganisationRepository appartenances;
    private final Horloge horloge;

    public RetirerOrganisationUtilisateurGestionnaire(UtilisateurRepository utilisateurs,
                                                      AppartenanceOrganisationRepository appartenances, Horloge horloge) {
        this.utilisateurs = utilisateurs;
        this.appartenances = appartenances;
        this.horloge = horloge;
    }

    @ModificationConfiguration(domaine = "identite.appartenance.retirer", objet = "utilisateur")
    public void traiter(RetirerOrganisationUtilisateurCommande commande) {
        utilisateurs.charger(commande.locataire(), commande.utilisateur()).orElseThrow(UtilisateurIntrouvable::new);
        appartenances.appliquer(commande.locataire(), SuccessionAppartenances.terminer(
                appartenances.enCours(commande.locataire(), commande.utilisateur()), horloge.aujourdhui()));
    }
}
