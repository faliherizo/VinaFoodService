package ca.vinaitsolution.vinafoodservice.menu.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.menu.application.port.HistoriqueMenusLecture;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ModificationMenuVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.CycleMenus;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.CycleNonModifiable;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.NouvelleVersionExistante;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.CycleMenusRepository;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ModificationMenu;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Motif;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Doublure du port d'écriture des cycles et de leur historique ; mêmes garanties que les adaptateurs JPA (suites de contrat). Rend
 * des copies.
 */
public final class CycleMenusRepositoryMemoire implements CycleMenusRepository, HistoriqueMenusLecture {

    private final Map<List<Object>, CycleMenus> cycles = new HashMap<>();
    private final Map<List<Object>, List<ModificationMenu>> historiques = new HashMap<>();

    @Override
    public void ajouter(CycleMenus cycle) {
        if (cycle.lignee().precedente().flatMap(precedente -> suivante(cycle.locataire(), precedente)).isPresent()) {
            throw new NouvelleVersionExistante();
        }
        cycles.put(List.of(cycle.locataire(), cycle.id()), copie(cycle));
    }

    /** Nouvelle version d'un cycle, s'il en a une (VF-90). */
    Optional<CycleId> suivante(LocataireId locataire, CycleId cycle) {
        return cycles.values().stream().filter(candidat -> candidat.locataire().equals(locataire))
                .filter(candidat -> candidat.lignee().precedente().filter(cycle::equals).isPresent()).map(CycleMenus::id).findFirst();
    }

    @Override
    public Optional<CycleMenus> charger(LocataireId locataire, CycleId cycle) {
        return Optional.ofNullable(cycles.get(List.of(locataire, cycle))).map(CycleMenusRepositoryMemoire::copie);
    }

    @Override
    public void mettreAJour(CycleMenus cycle) {
        CycleMenus courant = cycles.get(List.of(cycle.locataire(), cycle.id()));
        if (!courant.etat().estModifiable()) {
            throw new CycleNonModifiable();
        }
        Revision revision = courant.revision();
        if (!revision.version().equals(cycle.revision().version())) {
            throw revision.concurrente();
        }
        cycles.replace(List.of(cycle.locataire(), cycle.id()), new CycleMenus(cycle.id(), cycle.locataire(), cycle.planification(),
                new CycleMenus.Contenu(courant.etat(), cycle.exceptions(), courant.repas(), courant.details(), new CycleMenus.Suivi(
                        new Revision(revision.version().suivante(), revision.auteur(), revision.le()), courant.validation()))));
    }

    @Override
    public void enregistrer(CycleMenus cycle, VersionAgregat versionLue) {
        CycleMenus courant = cycles.get(List.of(cycle.locataire(), cycle.id()));
        if (!courant.revision().version().equals(versionLue)) {
            throw courant.revision().concurrente();
        }
        cycles.put(List.of(cycle.locataire(), cycle.id()), copie(cycle));
        historiques.computeIfAbsent(List.of(cycle.locataire(), cycle.id()), cle -> new ArrayList<>())
                .addAll(cycle.modifications());
    }

    @Override
    public Page<ModificationMenuVue> modifications(LocataireId locataire, CycleId cycle, Pagination pagination) {
        List<ModificationMenu> toutes = new ArrayList<>(historiques.getOrDefault(List.of(locataire, cycle), List.of()));
        Collections.reverse(toutes);
        return new Page<>(toutes.stream().skip(pagination.decalage()).limit(pagination.taille()).map(CycleMenusRepositoryMemoire::vue)
                .toList(), pagination.page(), pagination.taille(), toutes.size());
    }

    /** Copies de tous les cycles, pour la doublure de lecture. */
    List<CycleMenus> tous() {
        return cycles.values().stream().map(CycleMenusRepositoryMemoire::copie).toList();
    }

    private static ModificationMenuVue vue(ModificationMenu modification) {
        return new ModificationMenuVue(modification.repas().jour(), modification.repas().typeRepas().valeur(),
                new ModificationMenuVue.Choix(modification.changement().avant().stream().map(RecetteId::valeur).toList(),
                        modification.changement().apres().stream().map(RecetteId::valeur).toList(),
                        CompositionFabrique.parMets(modification.changement().variantesAvant()),
                        CompositionFabrique.parMets(modification.changement().variantesApres()),
                        modification.changement().recommandesEcartes().stream().map(RecetteId::valeur).collect(Collectors.toSet())),
                modification.motif().map(Motif::valeur), modification.par().sujet(), modification.le());
    }

    private static CycleMenus copie(CycleMenus cycle) {
        return new CycleMenus(cycle.id(), cycle.locataire(), cycle.planification(), new CycleMenus.Contenu(cycle.etat(),
                cycle.exceptions(), cycle.repas(), cycle.details(), new CycleMenus.Suivi(cycle.revision(), cycle.validation())));
    }
}
