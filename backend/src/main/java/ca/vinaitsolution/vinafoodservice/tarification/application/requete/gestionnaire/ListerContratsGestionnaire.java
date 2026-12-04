package ca.vinaitsolution.vinafoodservice.tarification.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.tarification.application.critere.CriteresContrats;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.ContratLecture;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.PorteeTarification;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.ListerContratsRequete;
import ca.vinaitsolution.vinafoodservice.tarification.application.service.VisibiliteTarification;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ContratVue;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.PermissionTarification;

/** Contrats par page, filtrés par fournisseur, état au jour (VF-03, CA-13) ; ceux de ses sites pour un chef de site (VF-03b). */
public class ListerContratsGestionnaire {

    private final ContratLecture lecture;
    private final PorteeTarification portee;
    private final VisibiliteTarification visibilite;
    private final Horloge horloge;

    public ListerContratsGestionnaire(ContratLecture lecture, PorteeTarification portee, VisibiliteTarification visibilite,
                                      Horloge horloge) {
        this.lecture = lecture;
        this.portee = portee;
        this.visibilite = visibilite;
        this.horloge = horloge;
    }

    /** @throws ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.TarificationHorsPortee pour un fournisseur */
    public Page<ContratVue> traiter(ListerContratsRequete requete) {
        return lecture.contrats(requete.locataire(), new CriteresContrats(requete.fournisseurId().map(FournisseurId::new),
                horloge.aujourdhui(), visibilite.sitesDesContrats(portee.perimetre(PermissionTarification.LIRE))), requete.pagination());
    }
}
