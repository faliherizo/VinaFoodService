package ca.vinaitsolution.vinafoodservice.inventaire.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.LignesPriseRequete;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.LignesDePrise;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.PaginationMemoire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.LignePriseVue;

/** Articles d'une prise, par nom, paginés (EF-32 ; VF-11, CA-8). */
public class LignesPriseGestionnaire {

    private final LignesDePrise lignes;

    public LignesPriseGestionnaire(LignesDePrise lignes) {
        this.lignes = lignes;
    }

    /** @throws ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.PriseIntrouvable hors du tenant ou de la portée */
    public Page<LignePriseVue> traiter(LignesPriseRequete requete) {
        return PaginationMemoire.page(lignes.lignes(requete.locataire(), requete.prise(), denree -> true), requete.pagination());
    }
}
