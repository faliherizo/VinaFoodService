package ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.finance.application.critere.CriteresTransferts;
import ca.vinaitsolution.vinafoodservice.finance.application.port.SitesFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.port.TransfertLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.ListerTransfertsRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.service.VerificationEnvoi;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.TransfertVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.SiteIntrouvable;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionFinance;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;

import java.util.UUID;

/**
 * Transferts d'un site de la portée de lecture (ADR 0101) selon l'onglet : envoyés, reçus, ou envoyés et à approuver (maquette 19).
 * Un site absent du tenant ou hors portée rend 404.
 */
public class ListerTransfertsGestionnaire {

    private final TransfertLecture lecture;
    private final SitesFinance sites;
    private final PorteeUtilisateur portee;

    public ListerTransfertsGestionnaire(TransfertLecture lecture, SitesFinance sites, PorteeUtilisateur portee) {
        this.lecture = lecture;
        this.sites = sites;
        this.portee = portee;
    }

    public Page<TransfertVue> traiter(ListerTransfertsRequete requete) {
        CriteresTransferts.Sens sens = CriteresTransferts.Sens.depuis(requete.sens());
        UUID site = requete.site().orElseThrow(() -> ValidationEchouee.surLeChamp("siteId", VerificationEnvoi.SITE_INVALIDE));
        if (!portee.autorise(PermissionFinance.LIRE.code(), site.toString())
                || sites.site(requete.locataire(), new SiteId(site)).isEmpty()) {
            throw new SiteIntrouvable();
        }
        return lecture.transferts(requete.locataire(), new CriteresTransferts(new SiteId(site), sens), requete.pagination());
    }
}
