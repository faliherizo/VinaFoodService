package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Variantes servies des mets d'un repas (VF-89) : seuls les mets servis autrement que selon leur composition prévue y figurent ; un
 * mets absent est servi tel que prévu.
 */
public record VariantesRepas(Map<RecetteId, VarianteServie> parMets) {

    public static final VariantesRepas AUCUNE = new VariantesRepas(Map.of());

    public VariantesRepas {
        Objects.requireNonNull(parMets, "parMets");
        Map<RecetteId, VarianteServie> servies = new HashMap<>();
        parMets.forEach((mets, variante) -> {
            if (!variante.estPrevue()) {
                servies.put(mets, variante);
            }
        });
        parMets = Map.copyOf(servies);
    }

    /** Variante servie de ce mets ; la composition prévue s'il n'en a pas. */
    public VarianteServie de(RecetteId mets) {
        return parMets.getOrDefault(mets, VarianteServie.PREVUE);
    }

    /** Les seules variantes des mets encore servis. */
    public VariantesRepas restreintes(List<RecetteId> mets) {
        Map<RecetteId, VarianteServie> gardees = new HashMap<>(parMets);
        gardees.keySet().retainAll(mets);
        return new VariantesRepas(gardees);
    }

    public boolean estVide() {
        return parMets.isEmpty();
    }
}
