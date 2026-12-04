package ca.vinaitsolution.vinafoodservice.prevision.domaine.politique;

import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.CodeStrategie;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Stratégies de prévision disponibles, par code (ADR 0104) : une stratégie s'ajoute en l'enregistrant, sans autre changement. */
public final class PolitiquesPrevision {

    private final Map<CodeStrategie, PolitiquePrevision> parCode = new EnumMap<>(CodeStrategie.class);

    public PolitiquesPrevision(List<PolitiquePrevision> strategies) {
        strategies.forEach(strategie -> parCode.put(strategie.code(), strategie));
        for (CodeStrategie code : CodeStrategie.values()) {
            if (!parCode.containsKey(code)) {
                throw new IllegalStateException("Stratégie de prévision sans implémentation : " + code.code());
            }
        }
    }

    public PolitiquePrevision strategie(CodeStrategie code) {
        return parCode.get(code);
    }
}
