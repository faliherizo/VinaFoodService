package ca.vinaitsolution.vinafoodservice.tarification.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.ContratLecture;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.PorteeTarification;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.LireContratRequete;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ContratDetailVue;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.PermissionTarification;

import java.util.Optional;

/** Fiche d'un contrat : sites, prix convenus, état au jour et version (VF-03, CA-13) ; vide s'il est inconnu. */
public class LireContratGestionnaire {

    private final ContratLecture lecture;
    private final PorteeTarification portee;
    private final Horloge horloge;

    public LireContratGestionnaire(ContratLecture lecture, PorteeTarification portee, Horloge horloge) {
        this.lecture = lecture;
        this.portee = portee;
        this.horloge = horloge;
    }

    public Optional<ContratDetailVue> traiter(LireContratRequete requete) {
        portee.exiger(PermissionTarification.LIRE);
        return lecture.contrat(requete.locataire(), requete.contrat(), horloge.aujourdhui());
    }
}
