package ca.vinaitsolution.vinafoodservice.menu.domaine.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueRecommandation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CodeRecommandation;

import java.util.List;
import java.util.SortedMap;
import java.util.TreeMap;

/** Stratégies de recommandation offertes par le logiciel (ADR 0143), injectées par la configuration, par code. */
public final class RegistreRecommandations {

    private final SortedMap<CodeRecommandation, PolitiqueRecommandation> strategies = new TreeMap<>();

    public RegistreRecommandations(List<PolitiqueRecommandation> politiques) {
        politiques.forEach(politique -> {
            if (strategies.putIfAbsent(politique.code(), politique) != null) {
                throw new IllegalArgumentException("Stratégie déclarée deux fois : " + politique.code().valeur());
            }
        });
    }

    /** Codes des stratégies offertes, par ordre alphabétique. */
    public List<CodeRecommandation> codes() {
        return List.copyOf(strategies.keySet());
    }

    /** @throws ValidationEchouee sur {@code strategie} si le logiciel ne l'offre pas */
    public PolitiqueRecommandation exiger(CodeRecommandation code) {
        PolitiqueRecommandation politique = strategies.get(code);
        if (politique == null) {
            throw ValidationEchouee.surLeChamp(CodeRecommandation.CHAMP, CodeRecommandation.INCONNUE);
        }
        return politique;
    }
}
