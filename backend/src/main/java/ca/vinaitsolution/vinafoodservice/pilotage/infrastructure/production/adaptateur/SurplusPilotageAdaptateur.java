package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.production.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresSurveillance;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.SurplusPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.EcheanceAlerteVue;
import ca.vinaitsolution.vinafoodservice.production.application.port.SurplusPublies;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/** Surplus utilisables d'un site, lus par le port publié de la production (VF-12, VF-14) ; en portions. */
@Component
public class SurplusPilotageAdaptateur implements SurplusPilotage {

    static final int SURPLUS_MAX = 100;

    private final SurplusPublies surplus;

    public SurplusPilotageAdaptateur(SurplusPublies surplus) {
        this.surplus = surplus;
    }

    @Override
    @LectureComposeeBornee(borne = "≤ 100 surplus d'un site")
    public List<EcheanceAlerteVue> utilisables(LocataireId locataire, CriteresSurveillance.Echeances jour) {
        return surplus.utilisables(locataire, jour.site().toString(), jour.auPlusTard(), SURPLUS_MAX).stream()
                .map(disponible -> new EcheanceAlerteVue(disponible.id(), disponible.nomMets(), Optional.empty(),
                        disponible.utiliserAuPlusTard(), disponible.portions(), Optional.empty())).toList();
    }
}
