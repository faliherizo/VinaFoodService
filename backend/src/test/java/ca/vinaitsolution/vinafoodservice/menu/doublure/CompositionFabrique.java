package ca.vinaitsolution.vinafoodservice.menu.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Accord;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CaracteristiquesMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CodeStrategie;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.DureeCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.FamilleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.FamillesDuMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.IntervalleMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MenusCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ParametresRegle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RegleAppliquee;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RegleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ReglesFigees;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDuCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Severite;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypePlatId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypeRepasId;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Valeurs d'essai de la composition des menus (VF-08) : identifiants aléatoires, aucune donnée réelle. */
public final class CompositionFabrique {

    public static final Instant MAINTENANT = Instant.parse("2026-11-02T14:00:00Z");
    public static final Acteur CHEF = new Acteur("chef-de-production");
    public static final Acteur CONTRATS = new Acteur("gestion-de-contrats");

    private CompositionFabrique() {
    }

    public static RecetteId recette() {
        return new RecetteId(UUID.randomUUID());
    }

    public static FamilleId famille() {
        return new FamilleId(UUID.randomUUID());
    }

    public static TypeRepasId typeRepas() {
        return new TypeRepasId(UUID.randomUUID());
    }

    public static TypePlatId typePlat() {
        return new TypePlatId(UUID.randomUUID());
    }

    /** Modification sur la version lue, par cet acteur, à {@link #MAINTENANT}. */
    /** Instantané d'approbation sans règle active (le tenant n'en a aucune qui vise le site). */
    public static ReglesFigees sansRegle() {
        return new ReglesFigees(Instant.EPOCH, List.of());
    }

    public static Modification modification(long versionLue, Acteur auteur) {
        return new Modification(new VersionAgregat(versionLue), auteur, MAINTENANT);
    }

    /** Menus d'un cycle de cette durée, sans journée d'exception. */
    public static MenusCycle menus(int duree, Map<RepasDuCycle, List<RecetteId>> repas) {
        return new MenusCycle(new DureeCycle(duree), Set.of(), new java.util.TreeMap<>(repas));
    }

    /** Mets d'un type de plat, de ces familles, sans intervalle de coût. */
    public static CaracteristiquesMets mets(Optional<TypePlatId> typePlat, Set<FamilleId> familles) {
        return new CaracteristiquesMets(typePlat, new FamillesDuMets(familles), Optional.empty());
    }

    /** Mets sans type ni famille, dans cet intervalle de coût. */
    public static CaracteristiquesMets metsDansIntervalle(IntervalleMets intervalle) {
        return new CaracteristiquesMets(Optional.empty(), FamillesDuMets.AUCUNE, Optional.of(intervalle));
    }

    public static ParametresRegle familles(Set<FamilleId> familles) {
        return new ParametresRegle(familles, List.of(), Optional.empty(), Set.of(), Set.of());
    }

    public static ParametresRegle accords(List<Accord> accords) {
        return new ParametresRegle(Set.of(), accords, Optional.empty(), Set.of(), Set.of());
    }

    public static ParametresRegle seuil(Optional<Integer> seuil) {
        return new ParametresRegle(Set.of(), List.of(), seuil, Set.of(), Set.of());
    }

    public static ParametresRegle couverture(Set<TypeRepasId> typesRepas, Set<TypePlatId> typesPlat) {
        return new ParametresRegle(Set.of(), List.of(), Optional.empty(), typesRepas, typesPlat);
    }

    public static RegleAppliquee regle(String strategie, ParametresRegle parametres, Severite severite) {
        return new RegleAppliquee(new RegleId(UUID.randomUUID()), new CodeStrategie(strategie), parametres, severite);
    }

    /** Variantes d'un repas telles que les vues les rendent : mets → (rang → denrée). */
    public static Map<java.util.UUID, Map<Integer, java.util.UUID>> parMets(
            ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.VariantesRepas variantes) {
        return variantes.parMets().entrySet().stream().collect(java.util.stream.Collectors.toMap(entree -> entree.getKey().valeur(),
                entree -> entree.getValue().choix()));
    }
}
