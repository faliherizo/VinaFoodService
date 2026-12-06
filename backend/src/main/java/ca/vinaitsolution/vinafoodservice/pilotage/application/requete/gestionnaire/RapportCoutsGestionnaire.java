package ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.LectureUniquePilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.RapportCoutsRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.AssemblageRapport;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.ParametresRapport;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.RapportProduit;
import ca.vinaitsolution.vinafoodservice.pilotage.application.validator.ParametresRapportValidation;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.LigneRapportVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.RapportCoutsVue;

import java.util.List;
import java.util.Objects;

/**
 * Rapport de coûts (EF-13 à EF-16), calculé à la lecture : le total et les facteurs portent sur toutes les lignes, la page n'en rend
 * qu'une partie ; les faits et les coûts sont lus dans une seule transaction en lecture seule (VF-34b, ADR 0163).
 */
public class RapportCoutsGestionnaire {

    private final AssemblageRapport assemblage;
    private final LectureUniquePilotage lecture;

    public RapportCoutsGestionnaire(AssemblageRapport assemblage, LectureUniquePilotage lecture) {
        this.assemblage = Objects.requireNonNull(assemblage, "assemblage");
        this.lecture = Objects.requireNonNull(lecture, "lecture");
    }

    @LectureComposeeBornee(borne = "≤ 200 sites de la portée ; ≤ 20 000 agrégats lus par période ; coûts lus par site et par lots de 500 "
            + "recettes ; lignes paginées (≤ 100)")
    public RapportCoutsVue traiter(RapportCoutsRequete requete) {
        ParametresRapport parametres = ParametresRapportValidation.rapport(requete.parametres());
        RapportProduit produit = lecture.lire(() -> assemblage.produire(requete.locataire(), parametres, requete.langue()));
        return produit.vue(page(produit.lignes(), requete.pagination()));
    }

    private static Page<LigneRapportVue> page(List<LigneRapportVue> lignes, Pagination pagination) {
        int debut = Math.min(pagination.decalage(), lignes.size());
        int fin = Math.min(debut + pagination.taille(), lignes.size());
        return new Page<>(lignes.subList(debut, fin), pagination.page(), pagination.taille(), lignes.size());
    }
}
