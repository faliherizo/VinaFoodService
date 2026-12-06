package ca.vinaitsolution.vinafoodservice.prevision.domaine.politique;

import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.CodeStrategiePopularite;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Stratégies de popularité disponibles, par code (ADR 0104) : chaque code offert a son implémentation. */
public final class PolitiquesPopularite {

    private final Map<CodeStrategiePopularite, PolitiquePopularite> parCode = new EnumMap<>(CodeStrategiePopularite.class);

    public PolitiquesPopularite(List<PolitiquePopularite> strategies) {
        strategies.forEach(strategie -> parCode.put(strategie.code(), strategie));
        for (CodeStrategiePopularite code : CodeStrategiePopularite.values()) {
            if (!parCode.containsKey(code)) {
                throw new IllegalStateException("Stratégie de popularité sans implémentation : " + code.code());
            }
        }
    }

    public PolitiquePopularite strategie(CodeStrategiePopularite code) {
        return parCode.get(code);
    }
}
