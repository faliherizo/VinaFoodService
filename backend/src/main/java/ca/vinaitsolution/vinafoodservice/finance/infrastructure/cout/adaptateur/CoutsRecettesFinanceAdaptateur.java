package ca.vinaitsolution.vinafoodservice.finance.infrastructure.cout.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.port.CoutsPublies;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.CoutPublieVue;
import ca.vinaitsolution.vinafoodservice.finance.application.port.CoutsRecettesFinance;
import ca.vinaitsolution.vinafoodservice.finance.domaine.service.CalculPrevisionnel;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SemaineIso;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Couche anticorruption vers les coûts de revient publiés (module cout) : au lundi de la semaine, par lots de 500 recettes. */
@Component
public class CoutsRecettesFinanceAdaptateur implements CoutsRecettesFinance {

    private final CoutsPublies couts;

    public CoutsRecettesFinanceAdaptateur(CoutsPublies couts) {
        this.couts = couts;
    }

    @Override
    public Map<UUID, CalculPrevisionnel.CoutRecette> couts(LocataireId locataire, SiteId site, SemaineIso semaine, Set<UUID> recettes) {
        List<UUID> triees = recettes.stream().sorted().toList();
        Map<UUID, CalculPrevisionnel.CoutRecette> chiffres = new HashMap<>();
        for (int debut = 0; debut < triees.size(); debut += CoutsPublies.RECETTES_MAX) {
            Set<UUID> lot = Set.copyOf(triees.subList(debut, Math.min(debut + CoutsPublies.RECETTES_MAX, triees.size())));
            couts.couts(locataire, new CoutsPublies.Demande(site.valeur(), semaine.du(), lot))
                    .forEach(cout -> chiffres.put(cout.recetteId(), cout(cout)));
        }
        return chiffres;
    }

    static CalculPrevisionnel.CoutRecette cout(CoutPublieVue cout) {
        return new CalculPrevisionnel.CoutRecette(Optional.ofNullable(cout.typePlatId()), cout.coutParPortion(), cout.estPartiel());
    }
}
