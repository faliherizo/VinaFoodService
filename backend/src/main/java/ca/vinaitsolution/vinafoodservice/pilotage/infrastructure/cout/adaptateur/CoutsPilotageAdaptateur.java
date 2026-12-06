package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.cout.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.port.CoutsHistoriques;
import ca.vinaitsolution.vinafoodservice.cout.application.port.CoutsPublies;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.CoutPublieVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.CoutsPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.CoutUnitaire;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Coûts datés publiés par le coût de revient, demandés par lots de {@value CoutsPublies#RECETTES_MAX} recettes. */
@Component
public class CoutsPilotageAdaptateur implements CoutsPilotage {

    private final CoutsHistoriques couts;

    public CoutsPilotageAdaptateur(CoutsHistoriques couts) {
        this.couts = couts;
    }

    @Override
    public Map<UUID, CoutUnitaire> couts(LocataireId locataire, Demande demande) {
        List<UUID> recettes = demande.recettes().stream().sorted().toList();
        Map<UUID, CoutUnitaire> chiffres = new HashMap<>();
        for (int debut = 0; debut < recettes.size(); debut += CoutsPublies.RECETTES_MAX) {
            Set<UUID> lot = Set.copyOf(recettes.subList(debut, Math.min(debut + CoutsPublies.RECETTES_MAX, recettes.size())));
            couts.couts(locataire, new CoutsHistoriques.Demande(demande.site(), demande.jourVersion(), demande.jourPrix(), lot))
                    .forEach(cout -> chiffres.put(cout.recetteId(), unitaire(cout)));
        }
        return chiffres;
    }

    static CoutUnitaire unitaire(CoutPublieVue cout) {
        return new CoutUnitaire(cout.coutParPortion(), cout.estPartiel());
    }
}
