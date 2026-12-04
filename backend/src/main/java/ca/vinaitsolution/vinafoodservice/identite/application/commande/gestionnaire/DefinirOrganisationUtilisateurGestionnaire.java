package ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.DefinirOrganisationUtilisateurCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.port.OrganisationsPartenaires;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.AppartenanceOrganisation;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.OrganisationPartenaireIntrouvable;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.UtilisateurIntrouvable;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.AppartenanceOrganisationRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.UtilisateurRepository;

/**
 * Rattache un utilisateur du tenant à l'organisation partenaire pour laquelle il travaille, ou l'y change (VF-01c, ADR 0101) ;
 * sa portée en découle dès la requête suivante.
 */
public class DefinirOrganisationUtilisateurGestionnaire {

    private final UtilisateurRepository utilisateurs;
    private final AppartenanceOrganisationRepository appartenances;
    private final OrganisationsPartenaires organisations;

    public DefinirOrganisationUtilisateurGestionnaire(UtilisateurRepository utilisateurs,
                                                      AppartenanceOrganisationRepository appartenances,
                                                      OrganisationsPartenaires organisations) {
        this.utilisateurs = utilisateurs;
        this.appartenances = appartenances;
        this.organisations = organisations;
    }

    @ModificationConfiguration(domaine = "identite.appartenance.definir", objet = "utilisateur")
    public void traiter(DefinirOrganisationUtilisateurCommande commande) {
        utilisateurs.charger(commande.locataire(), commande.utilisateur()).orElseThrow(UtilisateurIntrouvable::new);
        if (!organisations.existe(commande.locataire(), commande.organisation())) {
            throw new OrganisationPartenaireIntrouvable();
        }
        appartenances.enregistrer(new AppartenanceOrganisation(commande.locataire(), commande.utilisateur(), commande.organisation()));
    }
}
