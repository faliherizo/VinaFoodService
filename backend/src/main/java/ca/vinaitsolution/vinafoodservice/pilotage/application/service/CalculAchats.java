package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresFenetre;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.AchatsPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.ProductionPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AchatPilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.RapportTropVaste;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.ValeurPeriode;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Faits du rapport des achats (VF-51) : montants reçus de chaque période — réceptions attestées livrées dans la période, au prix de
 * la réception (substitution comprise) —, par site, fournisseur et denrée, sur les jours de la tranche lue (VF-98). Une lecture qui
 * dépasse sa borne est refusée (422).
 */
public record CalculAchats(AchatsPilotage achats) implements CalculFaits {

    public CalculAchats {
        Objects.requireNonNull(achats, "achats");
    }

    @Override
    public CalculRapport.Faits lire(LocataireId locataire, LectureTranche lecture) {
        if (lecture.sites().isEmpty()) {
            return new CalculRapport.Faits(List.of(), 0);
        }
        List<AchatPilotageVue> lus = achats.achats(locataire, new CriteresFenetre(lecture.sites(), lecture.jours()));
        if (lus.size() > ProductionPilotage.FAITS_MAX) {
            throw new RapportTropVaste();
        }
        return new CalculRapport.Faits(lus.stream().map(achat -> fait(achat, lecture.enB())).toList(), 0);
    }

    private static FaitRapport fait(AchatPilotageVue achat, boolean enB) {
        FaitRapport.Achat provenance = new FaitRapport.Achat(achat.provenance().fournisseurId(), achat.provenance().familleId());
        return new FaitRapport(new FaitRapport.Origine(achat.siteId(), Optional.empty(), achat.denree().id(), Optional.of(provenance)),
                achat.denree().nom(), ValeurPeriode.montant(achat.montant()).contribution(enB));
    }
}
