package ca.vinaitsolution.vinafoodservice.inventaire.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.SyntheseSiteRequete;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.AnalysePositions;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.ContexteInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.LecturesInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.ParametresInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.PriseLueVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.StockSiteVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.SyntheseSiteVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.SiteInventaireIntrouvable;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.AlerteStock;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PermissionInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PriseId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SeuilEcart;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;

import java.math.BigDecimal;

/** Synthèse de l'inventaire d'un site : valeur (EF-31), denrées à surveiller, dernière prise terminée et prise en cours. */
public class SyntheseSiteGestionnaire {

    private final ContexteInventaire contexte;
    private final LecturesInventaire lectures;

    public SyntheseSiteGestionnaire(ContexteInventaire contexte, LecturesInventaire lectures) {
        this.contexte = contexte;
        this.lectures = lectures;
    }

    /** @throws SiteInventaireIntrouvable si le site est hors de la portée de {@code inventaire.lire}, inconnu ou d'un autre tenant */
    @LectureComposeeBornee(borne = "un site : ≤ 6 000 positions et derniers comptes, une prise terminée, une prise en cours")
    public SyntheseSiteVue traiter(SyntheseSiteRequete requete) {
        LocataireId locataire = requete.locataire();
        SiteId site = requete.site();
        contexte.exigerSite(locataire, site, PermissionInventaire.LIRE);
        ParametresInventaireVue parametres = lectures.parametresCourants(locataire);
        AnalysePositions analyse = AnalysePositions.de(lectures.mouvements().positionsDuSite(locataire, site),
                lectures.prises().derniersComptages(locataire, site), new SeuilEcart(parametres.seuilEcart()));
        return new SyntheseSiteVue(site.valeur(), new StockSiteVue(site.valeur(), analyse.valeur(), analyse.nombreEnStock()),
                new SyntheseSiteVue.Surveillance(analyse.nombre(AlerteStock.STOCK_NEGATIF), analyse.nombre(AlerteStock.ECART_HORS_SEUIL),
                        parametres.seuilEcart()),
                lectures.prises().derniereTerminee(locataire, site).map(prise -> dernierePrise(locataire, prise)),
                lectures.prises().enCours(locataire, site).map(prise -> lectures.prise(locataire, prise)));
    }

    private SyntheseSiteVue.DernierePrise dernierePrise(LocataireId locataire, PriseLueVue prise) {
        return new SyntheseSiteVue.DernierePrise(prise.id(), prise.periodiciteId(), prise.termineeLe().orElseThrow(),
                lectures.mouvements().valeurDesEcarts(locataire, new PriseId(prise.id())).orElse(BigDecimal.ZERO));
    }
}
