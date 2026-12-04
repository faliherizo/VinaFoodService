package ca.vinaitsolution.vinafoodservice.tarification.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.PorteeTarification;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.ResumeQuarantaine;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.LireResumeQuarantaineRequete;
import ca.vinaitsolution.vinafoodservice.tarification.application.service.VisibiliteTarification;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ResumeQuarantaineVue;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.PermissionTarification;

/** Ce qui attend un examen dans le tenant : bandeau et onglet « Quarantaine » (VF-03, CA-12). */
public class LireResumeQuarantaineGestionnaire {

    private final ResumeQuarantaine resume;
    private final PorteeTarification portee;
    private final VisibiliteTarification visibilite;

    public LireResumeQuarantaineGestionnaire(ResumeQuarantaine resume, PorteeTarification portee, VisibiliteTarification visibilite) {
        this.resume = resume;
        this.portee = portee;
        this.visibilite = visibilite;
    }

    @ReferentielBorne
    public ResumeQuarantaineVue traiter(LireResumeQuarantaineRequete requete) {
        return resume.resume(requete.locataire(),
                visibilite.fournisseurs(requete.locataire(), portee.perimetre(PermissionTarification.LIRE)));
    }
}
