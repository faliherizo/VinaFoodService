package ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.integration.application.critere.CriteresAvis;
import ca.vinaitsolution.vinafoodservice.integration.application.port.EchangeLecture;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.ListerAvisRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.service.PorteeEchanges;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.AvisResumeVue;

/** Avis de livraison reçus, des sites de la portée de l'utilisateur seulement (ADR 0101), filtrés par numéro de commande. */
public class ListerAvisGestionnaire {

    private final EchangeLecture lecture;
    private final PorteeEchanges portee;

    public ListerAvisGestionnaire(EchangeLecture lecture, PorteeEchanges portee) {
        this.lecture = lecture;
        this.portee = portee;
    }

    public Page<AvisResumeVue> traiter(ListerAvisRequete requete) {
        return lecture.avis(requete.locataire(), new CriteresAvis(requete.numeroCommande(), portee.sitesDesAvis()), requete.pagination());
    }
}
