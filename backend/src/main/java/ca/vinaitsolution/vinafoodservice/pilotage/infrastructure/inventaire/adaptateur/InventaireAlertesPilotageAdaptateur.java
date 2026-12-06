package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.inventaire.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.SurveillanceInventairePubliee;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.PositionSurveilleeVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresSurveillance;
import ca.vinaitsolution.vinafoodservice.pilotage.application.mappeur.ParSiteMappeur;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.InventaireAlertesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.EcheanceAlerteVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.PositionAlerteVue;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Lots à échéance, registre de congélation et positions de plusieurs sites, lus par le port publié de l'inventaire (VF-14, VF-34b). */
@Component
public class InventaireAlertesPilotageAdaptateur implements InventaireAlertesPilotage {

    private final SurveillanceInventairePubliee surveillance;

    public InventaireAlertesPilotageAdaptateur(SurveillanceInventairePubliee surveillance) {
        this.surveillance = surveillance;
    }

    @Override
    @LectureComposeeBornee(borne = "≤ 200 sites ; par site, ≤ 100 lots")
    public Map<UUID, List<EcheanceAlerteVue>> lots(LocataireId locataire, CriteresSurveillance.Echeances echeances) {
        return ParSiteMappeur.traduire(surveillance.lotsAEcheance(locataire, ParSiteMappeur.textes(echeances.sites()),
                echeances.auPlusTard()), lot -> new EcheanceAlerteVue(lot.id(), lot.nomDenree(), lot.numero(), lot.peremption(),
                lot.restant().valeur(), Optional.of(lot.restant().uniteId())));
    }

    @Override
    @LectureComposeeBornee(borne = "≤ 200 sites ; par site, ≤ 100 inscriptions du registre")
    public Map<UUID, List<EcheanceAlerteVue>> congelations(LocataireId locataire, CriteresSurveillance.Echeances echeances) {
        return ParSiteMappeur.traduire(surveillance.congelationsAEcheance(locataire, ParSiteMappeur.textes(echeances.sites()),
                echeances.auPlusTard()), congelation -> new EcheanceAlerteVue(congelation.id(), congelation.nom(), Optional.empty(),
                congelation.utiliserAuPlusTard(), congelation.restante(), congelation.uniteId()));
    }

    @Override
    @LectureComposeeBornee(borne = "≤ 200 sites ; par site, ≤ 6 000 positions")
    public Map<UUID, List<PositionAlerteVue>> positions(LocataireId locataire, CriteresSurveillance.Positions positions) {
        return ParSiteMappeur.traduire(surveillance.positions(locataire, ParSiteMappeur.textes(positions.sites()),
                new SurveillanceInventairePubliee.Selection(positions.denrees(), positions.ecartMinimumPourcentage()
                        .map(BigDecimal::valueOf))), InventaireAlertesPilotageAdaptateur::position);
    }

    private static PositionAlerteVue position(PositionSurveilleeVue position) {
        return new PositionAlerteVue(position.denreeId(), position.nom(), position.unitePrincipaleId(), position.theorique(),
                position.dernierCompte().map(compte -> new PositionAlerteVue.Compte(compte.quantite(), compte.le(),
                        compte.ecartPourcentage())));
    }
}
