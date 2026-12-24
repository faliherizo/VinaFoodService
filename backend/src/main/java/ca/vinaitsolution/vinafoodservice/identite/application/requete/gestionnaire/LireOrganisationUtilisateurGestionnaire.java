package ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.identite.application.port.AccesLecture;
import ca.vinaitsolution.vinafoodservice.identite.application.port.AppartenanceOrganisationLecture;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.LireOrganisationUtilisateurRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.AppartenanceVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.OrganisationUtilisateurVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.UtilisateurIntrouvable;

import java.time.LocalDate;
import java.util.List;

/**
 * Appartenance d'un utilisateur du tenant en vigueur au jour de l'horloge — celle qui fait sa portée — et son historique daté
 * (VF-01c, ADR 0201). Aucune en vigueur : il n'a aucun accès.
 */
public class LireOrganisationUtilisateurGestionnaire {

    private final AccesLecture utilisateurs;
    private final AppartenanceOrganisationLecture appartenances;
    private final Horloge horloge;

    public LireOrganisationUtilisateurGestionnaire(AccesLecture utilisateurs, AppartenanceOrganisationLecture appartenances,
                                                   Horloge horloge) {
        this.utilisateurs = utilisateurs;
        this.appartenances = appartenances;
        this.horloge = horloge;
    }

    /** L'historique est borné comme celui du port : 200 périodes au plus, la plus récente d'abord. */
    @ReferentielBorne
    public OrganisationUtilisateurVue traiter(LireOrganisationUtilisateurRequete requete) {
        utilisateurs.utilisateur(requete.locataire(), requete.utilisateur()).orElseThrow(UtilisateurIntrouvable::new);
        List<AppartenanceVue> historique = appartenances.historique(requete.locataire(), requete.utilisateur());
        LocalDate aujourdhui = horloge.aujourdhui();
        return new OrganisationUtilisateurVue(historique.stream().filter(periode -> periode.couvre(aujourdhui)).findFirst(), historique);
    }
}
