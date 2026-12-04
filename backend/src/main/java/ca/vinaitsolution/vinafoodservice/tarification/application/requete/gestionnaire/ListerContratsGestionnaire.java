package ca.vinaitsolution.vinafoodservice.tarification.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.tarification.application.critere.CriteresContrats;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.ContratLecture;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.PorteeTarification;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.ListerContratsRequete;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ContratVue;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.PermissionTarification;

/** Contrats d'approvisionnement par page, état évalué au jour (VF-03, CA-11 et CA-13). */
public class ListerContratsGestionnaire {

    private final ContratLecture lecture;
    private final PorteeTarification portee;
    private final Horloge horloge;

    public ListerContratsGestionnaire(ContratLecture lecture, PorteeTarification portee, Horloge horloge) {
        this.lecture = lecture;
        this.portee = portee;
        this.horloge = horloge;
    }

    public Page<ContratVue> traiter(ListerContratsRequete requete) {
        portee.exiger(PermissionTarification.LIRE);
        return lecture.contrats(requete.locataire(), new CriteresContrats(requete.fournisseurId().map(FournisseurId::new),
                horloge.aujourdhui()), requete.pagination());
    }
}
