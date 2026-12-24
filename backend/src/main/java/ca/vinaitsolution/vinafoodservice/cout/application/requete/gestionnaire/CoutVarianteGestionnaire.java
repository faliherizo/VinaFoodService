package ca.vinaitsolution.vinafoodservice.cout.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.cout.application.requete.CoutVarianteRequete;
import ca.vinaitsolution.vinafoodservice.cout.application.service.ChiffrageDesRecettes;
import ca.vinaitsolution.vinafoodservice.cout.application.service.ContexteLecture;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.CoutLotVue;
import ca.vinaitsolution.vinafoodservice.cout.domaine.exception.SiteCoutIntrouvable;

import java.util.Optional;

/**
 * Coût d'une version de recette et de son lot à un site de la portée (VF-88, EF-02, EF-05, EF-08) : la composition effective de la
 * variante est publiée par le bottin (mêmes choix que la nutrition, ADR 0115), puis chiffrée par les mêmes règles que le coût des
 * recettes (fournisseur du site, offre la moins chère, coût partiel, intervalle, facteurs ; ADR 0116). Vide si la recette ou la
 * version est inconnue ou d'un autre tenant, et pour qui ne lit pas le bottin : les lignes exposent la composition d'une version,
 * brouillon compris (API3).
 */
public class CoutVarianteGestionnaire {

    private final ChiffrageDesRecettes chiffrage;
    private final ContexteLecture contexte;

    public CoutVarianteGestionnaire(ChiffrageDesRecettes chiffrage, ContexteLecture contexte) {
        this.chiffrage = chiffrage;
        this.contexte = contexte;
    }

    /**
     * @throws SiteCoutIntrouvable si le site est hors de la portée de lecture des coûts, inconnu ou d'un autre tenant
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee sur {@code substitution} si un choix n'est
     *         pas prévu par la version
     */
    public Optional<CoutLotVue> traiter(CoutVarianteRequete requete) {
        contexte.exigerSite(requete.locataire(), requete.site());
        if (!contexte.litLesRecettes()) {
            return Optional.empty();
        }
        return chiffrage.chiffrerVariante(requete, contexte.jour(requete.jour()));
    }
}
