package ca.vinaitsolution.vinafoodservice.prevision.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.TypesPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.application.requete.PrevoirPresencesRequete;
import ca.vinaitsolution.vinafoodservice.prevision.application.service.CalculPrevisions;
import ca.vinaitsolution.vinafoodservice.prevision.application.service.EnvironnementPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.application.service.PeriodeConsultation;
import ca.vinaitsolution.vinafoodservice.prevision.application.service.SourcesPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.PrevisionPresencesVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.TypePrevisionVue;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.ParametresPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.politique.PolitiquesPrevision;

import java.util.List;
import java.util.Optional;

/**
 * Prévision des présences d'un site de la portée de lecture, sur 1 à 31 jours (VF-16, CA-5 à CA-9) : la stratégie choisie par
 * le tenant, appliquée à chaque repas d'un type désigné en vigueur, avec l'historique de sa fenêtre et les facteurs déclarés.
 */
public class PrevoirPresencesGestionnaire {

    static final int JOURS_MAXIMUM = 31;

    private final SourcesPrevision sources;
    private final TypesPrevision types;
    private final PolitiquesPrevision strategies;
    private final EnvironnementPrevision environnement;

    public PrevoirPresencesGestionnaire(SourcesPrevision sources, TypesPrevision types, PolitiquesPrevision strategies,
                                        EnvironnementPrevision environnement) {
        this.sources = sources;
        this.types = types;
        this.strategies = strategies;
        this.environnement = environnement;
    }

    @LectureComposeeBornee(borne = "période de 1 à 31 jours × types de repas désignés (≤ 200) ; fenêtre ≤ 90 jours ; facteurs ≤ 1 000")
    public PrevisionPresencesVue traiter(PrevoirPresencesRequete requete) {
        environnement.site().verifier(requete.locataire(), requete.site());
        PeriodeConsultation.verifier(requete.du(), requete.au(), JOURS_MAXIMUM, PeriodeConsultation.PREVISION_INVALIDE);
        ParametresPrevision parametres = sources.parametres().charger(requete.locataire())
                .orElseGet(() -> ParametresPrevision.parDefaut(requete.locataire()));
        String strategie = parametres.reglage().strategie().code();
        long version = parametres.revision().version().numero();
        Optional<List<TypePrevisionVue>> repas = types.types(requete.locataire(), TypesPrevision.ROLE_REPAS);
        if (repas.isEmpty()) {
            return new PrevisionPresencesVue(strategie, version, false, List.of());
        }
        List<TypePrevisionVue> enVigueur = repas.get().stream().filter(TypePrevisionVue::estEnVigueur).toList();
        CalculPrevisions calcul = CalculPrevisions.charger(sources, requete, parametres.reglage(), environnement.horloge());
        return new PrevisionPresencesVue(strategie, version, true,
                calcul.lignes(strategies.strategie(parametres.reglage().strategie()), enVigueur));
    }
}
