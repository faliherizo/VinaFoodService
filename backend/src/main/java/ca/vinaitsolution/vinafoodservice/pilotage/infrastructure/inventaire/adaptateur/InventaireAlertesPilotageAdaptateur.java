package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.inventaire.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.SurveillanceInventairePubliee;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.PositionSurveilleeVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresSurveillance;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.InventaireAlertesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.EcheanceAlerteVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.PositionAlerteVue;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/** Lots à échéance, registre de congélation et positions, lus par le port publié de l'inventaire (VF-14). */
@Component
public class InventaireAlertesPilotageAdaptateur implements InventaireAlertesPilotage {

    private final SurveillanceInventairePubliee surveillance;

    public InventaireAlertesPilotageAdaptateur(SurveillanceInventairePubliee surveillance) {
        this.surveillance = surveillance;
    }

    @Override
    @LectureComposeeBornee(borne = "≤ 100 lots d'un site")
    public List<EcheanceAlerteVue> lots(LocataireId locataire, CriteresSurveillance.Echeances echeances) {
        return surveillance.lotsAEcheance(locataire, echeances.site().toString(), echeances.auPlusTard()).stream()
                .map(lot -> new EcheanceAlerteVue(lot.id(), lot.nomDenree(), lot.numero(), lot.peremption(), lot.restant().valeur(),
                        Optional.of(lot.restant().uniteId()))).toList();
    }

    @Override
    @LectureComposeeBornee(borne = "≤ 100 inscriptions du registre d'un site")
    public List<EcheanceAlerteVue> congelations(LocataireId locataire, CriteresSurveillance.Echeances echeances) {
        return surveillance.congelationsAEcheance(locataire, echeances.site().toString(), echeances.auPlusTard()).stream()
                .map(congelation -> new EcheanceAlerteVue(congelation.id(), congelation.nom(), Optional.empty(),
                        congelation.utiliserAuPlusTard(), congelation.restante(), congelation.uniteId())).toList();
    }

    @Override
    @LectureComposeeBornee(borne = "≤ 6 000 positions d'un site")
    public List<PositionAlerteVue> positions(LocataireId locataire, CriteresSurveillance.Positions positions) {
        return surveillance.positions(locataire, positions.site().toString(), new SurveillanceInventairePubliee.Selection(
                        positions.denrees(), positions.ecartMinimumPourcentage().map(BigDecimal::valueOf))).stream()
                .map(InventaireAlertesPilotageAdaptateur::position).toList();
    }

    private static PositionAlerteVue position(PositionSurveilleeVue position) {
        return new PositionAlerteVue(position.denreeId(), position.nom(), position.unitePrincipaleId(), position.theorique(),
                position.dernierCompte().map(compte -> new PositionAlerteVue.Compte(compte.quantite(), compte.le(),
                        compte.ecartPourcentage())));
    }
}
