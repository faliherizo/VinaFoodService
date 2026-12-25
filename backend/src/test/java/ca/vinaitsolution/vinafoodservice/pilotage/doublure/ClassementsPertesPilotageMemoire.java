package ca.vinaitsolution.vinafoodservice.pilotage.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.ClassementsPertesPilotage;
import ca.vinaitsolution.vinafoodservice.production.application.port.ProductionPubliee;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/** Doublure mémoire de {@link ClassementsPertesPilotage} : catalogues désignés par tenant et par rôle (VF-98). */
public final class ClassementsPertesPilotageMemoire implements ClassementsPertesPilotage {

    private static final String LANGUE_DE_REFERENCE = "fr-CA";

    private final Map<LocataireId, Map<String, Map<UUID, Map<String, String>>>> designes = new HashMap<>();

    public void designer(LocataireId locataire, String role, Map<UUID, Map<String, String>> valeurs) {
        designes.computeIfAbsent(locataire, cle -> new HashMap<>()).put(role, Map.copyOf(valeurs));
    }

    @Override
    public Map<UUID, String> causes(LocataireId locataire, String langue) {
        return libelles(locataire, ProductionPubliee.ROLE_CAUSES_PERTE, langue);
    }

    @Override
    public Map<UUID, String> categories(LocataireId locataire, String langue) {
        return libelles(locataire, ProductionPubliee.ROLE_CATEGORIES_PERTE, langue);
    }

    private Map<UUID, String> libelles(LocataireId locataire, String role, String langue) {
        return designes.getOrDefault(locataire, Map.of()).getOrDefault(role, Map.of()).entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, entree -> entree.getValue().getOrDefault(langue,
                        entree.getValue().get(LANGUE_DE_REFERENCE))));
    }
}
