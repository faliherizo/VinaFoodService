package ca.vinaitsolution.vinafoodservice.prevision.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.TypesMets;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.TypePlatId;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** Doublure en mémoire du type de plat des mets actifs (VF-17). */
public final class TypesMetsMemoire implements TypesMets {

    private final Map<LocataireId, Map<RecetteId, TypePlatId>> types = new HashMap<>();

    public TypesMetsMemoire typer(LocataireId locataire, RecetteId recette, TypePlatId type) {
        types.computeIfAbsent(locataire, cle -> new HashMap<>()).put(recette, type);
        return this;
    }

    @Override
    public Map<RecetteId, TypePlatId> types(LocataireId locataire, Set<RecetteId> recettes) {
        Map<RecetteId, TypePlatId> connus = types.getOrDefault(locataire, Map.of());
        return recettes.stream().filter(connus::containsKey).collect(Collectors.toUnmodifiableMap(recette -> recette, connus::get));
    }
}
