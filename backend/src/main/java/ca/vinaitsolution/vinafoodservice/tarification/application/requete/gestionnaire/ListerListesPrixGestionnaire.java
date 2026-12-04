package ca.vinaitsolution.vinafoodservice.tarification.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.tarification.application.critere.CriteresListesPrix;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.ListePrixLecture;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.PorteeTarification;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.ListerListesPrixRequete;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ListePrixVue;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.PermissionTarification;

/** Listes de prix du tenant par page, les plus récentes en vigueur d'abord (VF-03, CA-12). */
public class ListerListesPrixGestionnaire {

    private final ListePrixLecture lecture;
    private final PorteeTarification portee;

    public ListerListesPrixGestionnaire(ListePrixLecture lecture, PorteeTarification portee) {
        this.lecture = lecture;
        this.portee = portee;
    }

    public Page<ListePrixVue> traiter(ListerListesPrixRequete requete) {
        portee.exiger(PermissionTarification.LIRE);
        return lecture.listes(requete.locataire(), new CriteresListesPrix(requete.fournisseurId().map(FournisseurId::new),
                requete.quarantaine()), requete.pagination());
    }
}
