package ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.LectureUniquePilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.AlertesRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.CalculAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.ResultatAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.application.validator.AlertesValidation;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AlerteVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AlertesPilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.EtatAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.GraviteAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAlerte;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Alertes lisibles par l'utilisateur (EF-47, maquette 01) : calculées à la lecture, filtrées par site, type, gravité et état (sans
 * état demandé : les alertes actives), de la plus grave à la moins grave, puis paginées ; toutes les sources sont lues dans une seule
 * transaction en lecture seule (VF-34b, ADR 0163).
 */
public class AlertesGestionnaire {

    private final CalculAlertes calcul;
    private final LectureUniquePilotage lecture;

    public AlertesGestionnaire(CalculAlertes calcul, LectureUniquePilotage lecture) {
        this.calcul = Objects.requireNonNull(calcul, "calcul");
        this.lecture = Objects.requireNonNull(lecture, "lecture");
    }

    /**
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee           sur un type, une gravité ou un
     *                                                                                               état inconnu
     * @throws ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.SitePilotageIntrouvable si le site demandé n'a aucune
     *                                                                                               alerte lisible
     */
    @LectureComposeeBornee(borne = "≤ 200 sites ; alertes calculées sous les bornes de chaque source ; une page de ≤ 100 alertes")
    public AlertesPilotageVue traiter(AlertesRequete requete) {
        AlertesRequete.Filtres filtres = requete.filtres();
        Optional<TypeAlerte> type = filtres.type().map(saisi -> AlertesValidation.type("type", saisi));
        Optional<GraviteAlerte> gravite = AlertesValidation.gravite(filtres.gravite());
        Optional<EtatAlerte> etat = AlertesValidation.etat(filtres.etat());
        ResultatAlertes resultat = lecture.lire(() -> calcul.alertes(requete.locataire(), filtres.site()));
        Predicate<AlerteVue> retenue = vue -> type.map(vue.alerte().type()::equals).orElse(true)
                && gravite.map(vue.alerte().gravite()::equals).orElse(true)
                && etat.map(vue.etat()::equals).orElseGet(() -> vue.etat().estActive());
        List<AlerteVue> filtrees = resultat.alertes().stream().filter(retenue).toList();
        return new AlertesPilotageVue(page(filtrees, requete.pagination()), resultat.sites(), resultat.indisponibles());
    }

    private static Page<AlerteVue> page(List<AlerteVue> alertes, Pagination pagination) {
        int debut = (int) Math.min(alertes.size(), (long) pagination.decalage());
        int fin = Math.min(alertes.size(), debut + pagination.taille());
        return new Page<>(alertes.subList(debut, fin), pagination.page(), pagination.taille(), alertes.size());
    }
}
