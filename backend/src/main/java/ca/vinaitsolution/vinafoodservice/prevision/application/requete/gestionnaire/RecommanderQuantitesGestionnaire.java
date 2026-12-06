package ca.vinaitsolution.vinafoodservice.prevision.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.prevision.application.requete.RecommanderQuantitesRequete;
import ca.vinaitsolution.vinafoodservice.prevision.application.service.RecommandationQuantites;
import ca.vinaitsolution.vinafoodservice.prevision.application.service.SiteLisible;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.QuantitesRecommandeesVue;

/**
 * Quantités recommandées des mets d'un repas d'un site de la portée de lecture (VF-18, EF-25, EF-64 ; ADR 0104, 0138) : au plus
 * {@value #METS_DEMANDES_MAX} mets demandés en plus de ceux du menu ; un site hors portée, inconnu ou d'un autre tenant rend 404.
 */
public class RecommanderQuantitesGestionnaire {

    static final int METS_DEMANDES_MAX = 30;
    static final String TROP_DE_METS = "prevision.quantites.mets-trop-nombreux";

    private final RecommandationQuantites recommandation;
    private final SiteLisible site;

    public RecommanderQuantitesGestionnaire(RecommandationQuantites recommandation, SiteLisible site) {
        this.recommandation = recommandation;
        this.site = site;
    }

    @LectureComposeeBornee(borne = "un repas : mets ≤ 30 demandés plus ceux du menu ; présences d'un jour ; popularité (fenêtre ≤ 730 "
            + "jours, portions servies ≤ 25 000, mets ≤ 1 000) ; consommation (fenêtre ≤ 365 jours, portions servies ≤ 25 000)")
    public QuantitesRecommandeesVue traiter(RecommanderQuantitesRequete requete) {
        if (requete.recettes().size() > METS_DEMANDES_MAX) {
            throw ValidationEchouee.surLeChamp("recettes", TROP_DE_METS);
        }
        site.verifier(requete.locataire(), requete.site());
        return recommandation.recommander(requete);
    }
}
