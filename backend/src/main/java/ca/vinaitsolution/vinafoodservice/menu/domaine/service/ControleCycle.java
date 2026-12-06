package ca.vinaitsolution.vinafoodservice.menu.domaine.service;

import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueComposition;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CaracteristiquesMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MenusCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RapportControle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RegleAppliquee;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ResultatRegle;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Contrôle d'un cycle par les règles actives du tenant (EF-20 à EF-22) : chaque règle est évaluée par sa stratégie ; une règle dont
 * la stratégie n'est plus offerte est dite « stratégie indisponible » (jamais ignorée : bloquante, elle
 * bloque la soumission). Ordre : bloquantes d'abord, puis par stratégie, puis par identifiant.
 */
public final class ControleCycle {

    private static final Comparator<RegleAppliquee> ORDRE = Comparator.comparing(RegleAppliquee::severite)
            .thenComparing(RegleAppliquee::strategie).thenComparing(regle -> regle.id().valeur());

    private final RegistreStrategies registre;

    public ControleCycle(RegistreStrategies registre) {
        this.registre = Objects.requireNonNull(registre, "registre");
    }

    public RapportControle controler(List<RegleAppliquee> regles, MenusCycle menus, Map<RecetteId, CaracteristiquesMets> mets) {
        return new RapportControle(regles.stream().sorted(ORDRE).map(regle -> registre.strategie(regle.strategie())
                .map(politique -> ResultatRegle.evaluee(regle, politique.evaluer(menus, mets, regle.parametres()),
                        politique.facteurs(menus, mets, regle.parametres())))
                .orElseGet(() -> ResultatRegle.indisponible(regle))).toList());
    }

    /** Une des règles lit-elle l'intervalle du coût des mets ? Sinon, aucun coût n'est calculé pour le contrôle. */
    public boolean exigeCouts(List<RegleAppliquee> regles) {
        return regles.stream().anyMatch(regle -> registre.strategie(regle.strategie()).filter(PolitiqueComposition::exigeCouts).isPresent());
    }
}
