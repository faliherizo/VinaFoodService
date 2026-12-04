package ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.identite.application.port.AccesLecture;
import ca.vinaitsolution.vinafoodservice.identite.application.port.AppartenanceOrganisationLecture;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.LireOrganisationUtilisateurRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.OrganisationUtilisateurVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.UtilisateurIntrouvable;

import java.util.Optional;

/** Organisation partenaire d'un utilisateur du tenant ; vide : il relève du donneur d'ordre (VF-01c, CA-2). */
public class LireOrganisationUtilisateurGestionnaire {

    private final AccesLecture utilisateurs;
    private final AppartenanceOrganisationLecture appartenances;

    public LireOrganisationUtilisateurGestionnaire(AccesLecture utilisateurs, AppartenanceOrganisationLecture appartenances) {
        this.utilisateurs = utilisateurs;
        this.appartenances = appartenances;
    }

    public Optional<OrganisationUtilisateurVue> traiter(LireOrganisationUtilisateurRequete requete) {
        utilisateurs.utilisateur(requete.locataire(), requete.utilisateur()).orElseThrow(UtilisateurIntrouvable::new);
        return appartenances.organisationDe(requete.locataire(), requete.utilisateur()).map(organisation -> new OrganisationUtilisateurVue(organisation.valeur()));
    }
}
