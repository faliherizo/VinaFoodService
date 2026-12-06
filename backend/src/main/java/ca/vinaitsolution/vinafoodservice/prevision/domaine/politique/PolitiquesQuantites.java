package ca.vinaitsolution.vinafoodservice.prevision.domaine.politique;

import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.CodeStrategieQuantites;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Stratégies de quantités disponibles, par code (ADR 0104, 0138) : chaque code offert a son implémentation. */
public final class PolitiquesQuantites {

    private final Map<CodeStrategieQuantites, PolitiqueQuantites> parCode = new EnumMap<>(CodeStrategieQuantites.class);

    public PolitiquesQuantites(List<PolitiqueQuantites> strategies) {
        strategies.forEach(strategie -> parCode.put(strategie.code(), strategie));
        for (CodeStrategieQuantites code : CodeStrategieQuantites.values()) {
            if (!parCode.containsKey(code)) {
                throw new IllegalStateException("Stratégie de quantités sans implémentation : " + code.code());
            }
        }
    }

    public PolitiqueQuantites strategie(CodeStrategieQuantites code) {
        return parCode.get(code);
    }
}
