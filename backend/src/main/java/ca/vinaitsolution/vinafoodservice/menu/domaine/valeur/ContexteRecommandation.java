package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Ce qu'une stratégie de recommandation lit (ADR 0143) : les menus du cycle et son premier jour, l'horizon, les mets connus (cycle,
 * candidats, surplus), les candidats par type de plat, les surplus du site, l'historique servi et l'admission par les règles actives.
 * L'application ne lit que ce que la stratégie exige ; le reste est vide.
 */
public record ContexteRecommandation(MenusCycle menus, LocalDate debut, Horizon horizon, Map<RecetteId, MetsConnu> mets,
                                     Map<TypePlatId, List<RecetteId>> candidats, List<SurplusAReemployer> surplus,
                                     List<ServiceObserve> historique, Admission admission) {

    public ContexteRecommandation {
        Objects.requireNonNull(menus, "menus");
        Objects.requireNonNull(debut, "debut");
        Objects.requireNonNull(horizon, "horizon");
        mets = Map.copyOf(mets);
        candidats = Map.copyOf(candidats);
        surplus = List.copyOf(surplus);
        historique = List.copyOf(historique);
        Objects.requireNonNull(admission, "admission");
    }

    /** Type de plat d'un mets connu ; aucun pour un mets inconnu ou non typé. */
    public Optional<TypePlatId> type(RecetteId recette) {
        return Optional.ofNullable(mets.get(recette)).flatMap(MetsConnu::type);
    }

    /** Repas de l'horizon hors des jours d'événement (journées d'exception), par date puis par repas. */
    public List<RepasDate> repasOrdinaires() {
        return horizon.repas(menus, debut).stream().filter(repas -> !menus.estException(repas.repas().jour())).toList();
    }

    /** Jours d'événement de l'horizon : leurs repas sont laissés à la journée thématique. */
    public long evenements() {
        return horizon.evenements(menus, debut);
    }
}
