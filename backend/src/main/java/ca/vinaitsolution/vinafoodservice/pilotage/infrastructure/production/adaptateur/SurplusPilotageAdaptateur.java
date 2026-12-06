package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.production.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresSurveillance;
import ca.vinaitsolution.vinafoodservice.pilotage.application.mappeur.ParSiteMappeur;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.SurplusPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.EcheanceAlerteVue;
import ca.vinaitsolution.vinafoodservice.production.application.port.SurplusPublies;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Surplus utilisables de plusieurs sites, lus en une fois par le port publié de la production (VF-12, VF-14, VF-34b) ; en portions. */
@Component
public class SurplusPilotageAdaptateur implements SurplusPilotage {

    static final int SURPLUS_MAX = 100;

    private final SurplusPublies surplus;

    public SurplusPilotageAdaptateur(SurplusPublies surplus) {
        this.surplus = surplus;
    }

    @Override
    @LectureComposeeBornee(borne = "≤ 200 sites ; par site, ≤ 100 surplus")
    public Map<UUID, List<EcheanceAlerteVue>> utilisables(LocataireId locataire, CriteresSurveillance.Echeances jour) {
        return ParSiteMappeur.traduire(surplus.utilisablesDesSites(locataire, ParSiteMappeur.textes(jour.sites()), jour.auPlusTard(),
                SURPLUS_MAX), disponible -> new EcheanceAlerteVue(disponible.id(), disponible.nomMets(), Optional.empty(),
                disponible.utiliserAuPlusTard(), disponible.portions(), Optional.empty()));
    }
}
