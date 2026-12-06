package ca.vinaitsolution.vinafoodservice.menu.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.port.ChiffragesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.port.PertesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.port.PresencesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.port.StocksMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MetsChiffreVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.PresencesPrevuesVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ProductionObserveeVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Horizon;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PresencesPrevues;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypeRepasId;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Doublure des sources d'une simulation (VF-20) : mets chiffrés, présences prévues, stock et production observée fixés par l'essai,
 * quel que soit le site. Elle compte les lectures de chiffrage et retient la fenêtre de la production lue.
 */
public final class SimulationSourcesFixes implements ChiffragesMenu, PresencesMenu, StocksMenu, PertesMenu {

    private final Map<RecetteId, MetsChiffreVue> mets = new HashMap<>();
    private final Map<PresencesPrevues.RepasPrevu, Integer> presences = new HashMap<>();
    private final Map<UUID, BigDecimal> stocks = new HashMap<>();
    private final Map<RecetteId, ProductionObserveeVue> observees = new HashMap<>();
    private int lecturesDeChiffrage;
    private LocalDate[] fenetre = new LocalDate[0];

    /** Un mets chiffré, sous cet identifiant. */
    public void mets(RecetteId id, String nom, MetsChiffreVue.Ingredient... ingredients) {
        mets.put(id, new MetsChiffreVue(id.valeur(), nom, List.of(ingredients)));
    }

    /** Ingrédient nommé d'après sa denrée, sans unité ; une quantité ou un coût null est absent. */
    public static MetsChiffreVue.Ingredient ingredient(UUID denree, String quantite, String coutUnitaire) {
        return new MetsChiffreVue.Ingredient(denree, Optional.of("Denrée " + denree), Optional.empty(),
                Optional.ofNullable(quantite).map(BigDecimal::new), Optional.ofNullable(coutUnitaire).map(BigDecimal::new));
    }

    public void presences(LocalDate jour, TypeRepasId typeRepas, int nombre) {
        presences.put(new PresencesPrevues.RepasPrevu(jour, typeRepas), nombre);
    }

    public void stock(UUID denree, String quantite) {
        stocks.put(denree, new BigDecimal(quantite));
    }

    public void observee(RecetteId recette, String servies, String perdues) {
        observees.put(recette, new ProductionObserveeVue(new BigDecimal(servies), new BigDecimal(perdues)));
    }

    public int lecturesDeChiffrage() {
        return lecturesDeChiffrage;
    }

    /** Premier et dernier jour de la production lue. */
    public List<LocalDate> fenetre() {
        return List.of(fenetre);
    }

    @Override
    public Map<RecetteId, MetsChiffreVue> chiffrages(LocataireId locataire, SiteId site, LocalDate jour, Set<RecetteId> recettes) {
        lecturesDeChiffrage++;
        return mets.entrySet().stream().filter(entree -> recettes.contains(entree.getKey()))
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
    }

    @Override
    public PresencesPrevuesVue prevues(LocataireId locataire, SiteId site, Horizon periode) {
        return new PresencesPrevuesVue("contingents", presences.entrySet().stream()
                .filter(entree -> !entree.getKey().date().isBefore(periode.du()) && !entree.getKey().date().isAfter(periode.au()))
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue)));
    }

    @Override
    public Map<UUID, BigDecimal> stocks(LocataireId locataire, String site, Set<UUID> denrees) {
        return stocks.entrySet().stream().filter(entree -> denrees.contains(entree.getKey()))
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
    }

    @Override
    public Map<RecetteId, ProductionObserveeVue> observees(LocataireId locataire, SiteId site, LocalDate du, LocalDate au) {
        fenetre = new LocalDate[] {du, au};
        return Map.copyOf(observees);
    }
}
