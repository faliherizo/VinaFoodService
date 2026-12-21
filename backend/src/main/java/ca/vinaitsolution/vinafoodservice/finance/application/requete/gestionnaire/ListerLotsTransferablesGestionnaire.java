package ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.finance.application.port.SitesFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.port.StocksTransfert;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.ListerLotsTransferablesRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.service.VerificationEnvoi;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.LotStockVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.SiteIntrouvable;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionFinance;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;

import java.util.List;
import java.util.UUID;

/**
 * Lots en stock d'une denrée au site émetteur (VF-58 ; ADR 0185), premier périmé d'abord, au plus 100 : ce que l'envoi d'un transfert
 * peut désigner. Le site doit être dans la portée de {@code finance.transferer} (ADR 0101) ; sinon, ou s'il est absent du tenant, 404.
 */
public class ListerLotsTransferablesGestionnaire {

    private final StocksTransfert stocks;
    private final SitesFinance sites;
    private final PorteeUtilisateur portee;

    public ListerLotsTransferablesGestionnaire(StocksTransfert stocks, SitesFinance sites, PorteeUtilisateur portee) {
        this.stocks = stocks;
        this.sites = sites;
        this.portee = portee;
    }

    /**
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee sur {@code siteId} ou {@code denreeId}
     *                                                                                    manquant
     * @throws SiteIntrouvable si le site est absent du tenant ou hors portée
     */
    @ReferentielBorne
    public List<LotStockVue> traiter(ListerLotsTransferablesRequete requete) {
        ErreursValidation erreurs = new ErreursValidation();
        if (requete.site().isEmpty()) {
            erreurs.ajouter("siteId", VerificationEnvoi.SITE_INVALIDE);
        }
        if (requete.denree().isEmpty()) {
            erreurs.ajouter("denreeId", VerificationEnvoi.OBJET_INVALIDE);
        }
        erreurs.verifier();
        UUID site = requete.site().orElseThrow();
        if (!portee.autorise(PermissionFinance.TRANSFERER.code(), site.toString())
                || sites.site(requete.locataire(), new SiteId(site)).isEmpty()) {
            throw new SiteIntrouvable();
        }
        return stocks.lots(requete.locataire(), new SiteId(site), new DenreeId(requete.denree().orElseThrow()));
    }
}
