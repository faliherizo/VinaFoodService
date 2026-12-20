package ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.LectureUniquePilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.EvolutionCoutsRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.CalculRapport;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.FaitRapport;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.LecturesRapport;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.ParametresRapport;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.PorteePilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.SerieEvolution;
import ca.vinaitsolution.vinafoodservice.pilotage.application.validator.ParametresRapportValidation;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.EvolutionVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.PointEvolutionVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.SitePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AxeConsolidation;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Contribution;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.LigneRapport;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Periode;

import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Évolution d'un rapport dans le temps (EF-16) : le total de chacune des dernières périodes, sur les sites de la portée, lu dans une
 * seule transaction en lecture seule (VF-34b, ADR 0163).
 */
public class EvolutionCoutsGestionnaire {

    private final PorteePilotage portee;
    private final CalculRapport calcul;
    private final Horloge horloge;
    private final LectureUniquePilotage lecture;

    public EvolutionCoutsGestionnaire(PorteePilotage portee, CalculRapport calcul, Horloge horloge, LectureUniquePilotage lecture) {
        this.portee = Objects.requireNonNull(portee, "portee");
        this.calcul = Objects.requireNonNull(calcul, "calcul");
        this.horloge = Objects.requireNonNull(horloge, "horloge");
        this.lecture = Objects.requireNonNull(lecture, "lecture");
    }

    @LectureComposeeBornee(borne = "≤ 12 périodes ; pour chacune, les bornes du rapport (≤ 200 sites, ≤ 20 000 agrégats)")
    public EvolutionVue traiter(EvolutionCoutsRequete requete) {
        SerieEvolution serie = ParametresRapportValidation.serie(requete.serie(), requete.nombre());
        return lecture.lire(() -> evolution(requete, serie));
    }

    private EvolutionVue evolution(EvolutionCoutsRequete requete, SerieEvolution serie) {
        Set<UUID> sites = portee.perimetre(requete.locataire(), requete.site(), LecturesRapport.supplementaires(serie.rapport()))
                .stream().map(SitePilotageVue::id).collect(Collectors.toSet());
        Periode derniere = serie.periodicite().periode(requete.jusquAu().orElseGet(horloge::aujourdhui));
        return new EvolutionVue(serie.rapport(), serie.periodicite(), IntStream.range(0, serie.nombre())
                .mapToObj(rang -> serie.periodicite().decaler(derniere, rang - serie.nombre() + 1))
                .map(periode -> point(requete.locataire(), serie, periode, sites)).toList());
    }

    private PointEvolutionVue point(LocataireId locataire, SerieEvolution serie, Periode periode, Set<UUID> sites) {
        ParametresRapport parametres = new ParametresRapport(serie.rapport(), serie.periodicite(),
                new ParametresRapport.Periodes(periode, Optional.empty()), AxeConsolidation.ORGANISATION, Optional.empty());
        Contribution total = calcul.faits(locataire, parametres, sites, horloge.aujourdhui()).stream().map(FaitRapport::contribution)
                .reduce(Contribution.NULLE, Contribution::plus);
        return new PointEvolutionVue(periode, LigneRapport.de(total, false, false).a());
    }
}
