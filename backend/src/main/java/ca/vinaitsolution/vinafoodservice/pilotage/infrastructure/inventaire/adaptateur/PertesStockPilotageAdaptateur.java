package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.inventaire.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.PertesStockPubliees;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresSaisiesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.PertesStockPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.PerteStockPilotageVue;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Pertes supérieures au stock de plusieurs sites, lues en une fois par le port publié de l'inventaire (VF-39). */
@Component
public class PertesStockPilotageAdaptateur implements PertesStockPilotage {

    private final PertesStockPubliees pertes;

    public PertesStockPilotageAdaptateur(PertesStockPubliees pertes) {
        this.pertes = pertes;
    }

    @Override
    @LectureComposeeBornee(borne = "≤ 200 sites ; ≤ 20 000 pertes")
    public Map<UUID, List<PerteStockPilotageVue>> pertes(LocataireId locataire, CriteresSaisiesPilotage criteres) {
        Map<UUID, List<PerteStockPilotageVue>> parSite = new LinkedHashMap<>();
        pertes.pertesSuperieuresAuStock(locataire, new PertesStockPubliees.Demande(criteres.sites(), criteres.depuis(), criteres.jusqua()))
                .forEach((site, lues) -> parSite.put(site, lues.stream().map(perte -> new PerteStockPilotageVue(perte.mouvementId(),
                        perte.denreeId(), perte.survenueLe(), perte.perdue(), perte.stockAvant())).toList()));
        return parSite;
    }
}
