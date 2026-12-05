package ca.vinaitsolution.vinafoodservice.cout.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.cout.application.port.FournisseursSite;
import ca.vinaitsolution.vinafoodservice.cout.application.service.ContexteLecture;
import ca.vinaitsolution.vinafoodservice.cout.application.requete.FournisseursSiteRequete;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.FournisseurSiteVue;
import ca.vinaitsolution.vinafoodservice.cout.domaine.exception.SiteCoutIntrouvable;

import java.util.List;

/** Fournisseurs qui desservent un site de la portée à la date (VF-06, CA-1) ; vide : aucun contrat ne dessert le site. */
public class FournisseursSiteGestionnaire {

    private final FournisseursSite fournisseurs;
    private final ContexteLecture contexte;

    public FournisseursSiteGestionnaire(FournisseursSite fournisseurs, ContexteLecture contexte) {
        this.fournisseurs = fournisseurs;
        this.contexte = contexte;
    }

    /** @throws SiteCoutIntrouvable si le site est hors de la portée de lecture des coûts, inconnu ou d'un autre tenant */
    @ReferentielBorne
    public List<FournisseurSiteVue> traiter(FournisseursSiteRequete requete) {
        contexte.exigerSite(requete.locataire(), requete.site());
        return fournisseurs.fournisseurs(requete.locataire(), requete.site(), contexte.jour(requete.jour()));
    }
}
