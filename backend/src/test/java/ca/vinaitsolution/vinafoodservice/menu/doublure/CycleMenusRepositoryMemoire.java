package ca.vinaitsolution.vinafoodservice.menu.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.CycleMenus;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.CycleMenusRepository;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Doublure du port d'écriture des cycles ; mêmes garanties que l'adaptateur JPA (suite de contrat). Rend des copies. */
public final class CycleMenusRepositoryMemoire implements CycleMenusRepository {

    private final Map<List<Object>, CycleMenus> cycles = new HashMap<>();

    @Override
    public void ajouter(CycleMenus cycle) {
        cycles.put(List.of(cycle.locataire(), cycle.id()), copie(cycle));
    }

    @Override
    public Optional<CycleMenus> charger(LocataireId locataire, CycleId cycle) {
        return Optional.ofNullable(cycles.get(List.of(locataire, cycle))).map(CycleMenusRepositoryMemoire::copie);
    }

    @Override
    public void mettreAJour(CycleMenus cycle) {
        cycles.replace(List.of(cycle.locataire(), cycle.id()), copie(cycle));
    }

    /** Copies de tous les cycles, pour la doublure de lecture. */
    List<CycleMenus> tous() {
        return cycles.values().stream().map(CycleMenusRepositoryMemoire::copie).toList();
    }

    private static CycleMenus copie(CycleMenus cycle) {
        return new CycleMenus(cycle.id(), cycle.locataire(), cycle.planification(),
                new CycleMenus.Contenu(cycle.etat(), cycle.exceptions()));
    }
}
