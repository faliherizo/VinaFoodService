package ca.vinaitsolution.vinafoodservice.prevision.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.TypesPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.application.requete.EstimerPopulariteRequete;
import ca.vinaitsolution.vinafoodservice.prevision.application.service.DonneesPopularite;
import ca.vinaitsolution.vinafoodservice.prevision.application.service.EstimationsPopularite;
import ca.vinaitsolution.vinafoodservice.prevision.application.service.PublicationPopularite;
import ca.vinaitsolution.vinafoodservice.prevision.application.service.SiteLisible;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.PopulariteVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.PopularitesRepasVue;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.ParametresPopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.ChoixOfferts;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.TypePlatId;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Popularité relative d'un repas d'un site de la portée de lecture (VF-17, EF-23 ; ADR 0104) : configurations observées dans la
 * fenêtre, puis l'estimation de celle demandée ou, à défaut, de la plus observée.
 */
public class EstimerPopulariteGestionnaire {

    static final int CONFIGURATIONS_MAX = 20;

    private final EstimationsPopularite estimations;
    private final TypesPrevision types;
    private final SiteLisible site;

    public EstimerPopulariteGestionnaire(EstimationsPopularite estimations, TypesPrevision types, SiteLisible site) {
        this.estimations = estimations;
        this.types = types;
        this.site = site;
    }

    @LectureComposeeBornee(borne = "un repas ; fenêtre ≤ 730 jours, portions servies ≤ 25 000 lignes, mets ≤ 1 000 ; configurations ≤ 20")
    public PopularitesRepasVue traiter(EstimerPopulariteRequete requete) {
        Optional<ChoixOfferts> demandee = requete.typesPlat().isEmpty() ? Optional.empty()
                : Optional.of(ChoixOfferts.de(requete.typesPlat()));
        site.verifier(requete.locataire(), requete.site());
        ParametresPopularite parametres = estimations.parametres(requete.locataire());
        LocalDate jour = requete.jour().orElseGet(estimations.horloge()::aujourdhui);
        DonneesPopularite donnees = DonneesPopularite.charger(estimations.sources(), new DonneesPopularite.Cible(requete.locataire(),
                requete.site(), parametres.reglage(), Set.of(requete.typeRepas())), List.of(jour), estimations.horloge().aujourdhui());
        Map<ChoixOfferts, Integer> observees = donnees.configurations(requete.typeRepas(), jour);
        Optional<PopulariteVue> popularite = demandee.or(() -> observees.keySet().stream().findFirst())
                .map(configuration -> PublicationPopularite.vue(jour, requete.typeRepas(), configuration,
                        donnees.estimer(estimations.strategie(parametres), jour, requete.typeRepas(), configuration)));
        return new PopularitesRepasVue(parametres.reglage().strategie().code(), parametres.revision().version().numero(),
                types.types(requete.locataire(), TypesPrevision.ROLE_PLATS), observees.entrySet().stream().limit(CONFIGURATIONS_MAX)
                .map(entree -> new PopularitesRepasVue.ConfigurationObservee(entree.getKey().liste().stream().map(TypePlatId::valeur)
                        .toList(), entree.getValue())).toList(), popularite);
    }
}
