package ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CycleDetailVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CycleVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.JourneeExceptionVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MenusDuCycleVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.CycleMenus;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Commentaire;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.DureeCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.EtatCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.JourneeThematiqueId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Lignee;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MenusCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.NomCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ReglesFigees;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDuCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypeRepasId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Validation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.VarianteServie;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.VariantesRepas;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.jpa.CommentaireCelluleJpa;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.jpa.CycleMenusJpa;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.jpa.JourneeExceptionJpa;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.jpa.RegleFigeeJpa;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.jpa.RepasCycleJpa;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.jpa.VariantesColonnesJpa;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/** Entités JPA ⇄ agrégats et vues du module menu. */
public final class MenuPersistanceMappeur {

    private MenuPersistanceMappeur() {
    }

    /** Lignes du suivi d'un cycle tenues hors de sa table (VF-90) : commentaires par cellule du dernier retour, règles figées. */
    public record LignesSuivi(List<CommentaireCelluleJpa> commentaires, List<RegleFigeeJpa> regles) {

        public static final LignesSuivi AUCUNE = new LignesSuivi(List.of(), List.of());

        public LignesSuivi {
            commentaires = List.copyOf(commentaires);
            regles = List.copyOf(regles);
        }
    }

    public static CycleMenusJpa enregistrement(CycleMenus cycle) {
        CycleMenus.Planification planification = cycle.planification();
        return new CycleMenusJpa(new CycleMenusJpa.Identite(cycle.id().valeur(), cycle.locataire().valeur(), cycle.site().valeur()),
                new CycleMenusJpa.Description(planification.nom().valeur(), planification.duree().jours(), planification.debut(),
                        cycle.etat().name(), lignee(planification.lignee())), suivi(cycle),
                cycle.exceptions().entrySet().stream().map(exception -> new JourneeExceptionJpa(cycle.locataire().valeur(),
                        exception.getKey(), exception.getValue().valeur())).collect(Collectors.toSet()));
    }

    /** Suivi du cycle tel qu'il s'enregistre : version, dernière modification, soumission, décision, commentaire. */
    private static CycleMenusJpa.Suivi suivi(CycleMenus cycle) {
        Revision revision = cycle.revision();
        Validation validation = cycle.validation();
        return new CycleMenusJpa.Suivi(revision.version().numero(),
                revision.auteur().map(auteur -> new CycleMenusJpa.Evenement(auteur.sujet(), revision.le())),
                validation.soumission().map(MenuPersistanceMappeur::evenement),
                validation.decision().map(MenuPersistanceMappeur::evenement), validation.commentaire().map(Commentaire::valeur),
                validation.reglesFigees().map(ReglesFigees::le));
    }

    private static CycleMenusJpa.Lignee lignee(Lignee lignee) {
        return new CycleMenusJpa.Lignee(lignee.numero(), lignee.precedente().map(CycleId::valeur),
                lignee.derivation().map(derivation -> evenement(derivation.acte())));
    }

    private static Lignee lignee(CycleMenusJpa.Lignee lignee) {
        return new Lignee(lignee.numero(), lignee.precedente().flatMap(precedente -> lignee.creation()
                .map(creation -> new Lignee.Derivation(new CycleId(precedente), evenement(creation)))));
    }

    /** Lignes des commentaires par cellule de la validation du cycle, chacune sous un identifiant donné. */
    public static List<CommentaireCelluleJpa> commentaires(CycleMenus cycle, Supplier<UUID> identifiants) {
        return cycle.validation().cellules().entrySet().stream().sorted(Map.Entry.comparingByKey())
                .map(cellule -> new CommentaireCelluleJpa(new CommentaireCelluleJpa.Cle(cycle.locataire().valeur(), identifiants.get()),
                        cycle.id().valeur(), new CommentaireCelluleJpa.Cellule(cellule.getKey().jour(),
                        cellule.getKey().typeRepas().valeur(), cellule.getValue().valeur()))).toList();
    }

    /** Lignes des règles figées à l'approbation du cycle, chacune sous un identifiant donné ; aucune s'il n'en a pas. */
    public static List<RegleFigeeJpa> reglesFigees(CycleMenus cycle, Supplier<UUID> identifiants) {
        RegleFigeeJpa.Cycle cible = new RegleFigeeJpa.Cycle(cycle.locataire().valeur(), cycle.id().valeur());
        return cycle.validation().reglesFigees().map(ReglesFigees::regles).orElse(List.of()).stream()
                .map(figee -> ReglePersistanceMappeur.enregistrement(identifiants.get(), cible, figee)).toList();
    }

    /** Lignes des repas composés du cycle (nouvelle version qui les reprend, VF-90). */
    public static List<RepasCycleJpa> repas(CycleMenus cycle) {
        return cycle.repas().entrySet().stream().map(compose -> new RepasCycleJpa(new RepasCycleJpa.Cle(cycle.locataire().valeur(),
                cycle.id().valeur(), compose.getKey().jour(), compose.getKey().typeRepas().valeur()),
                compose.getValue().stream().map(RecetteId::valeur).toList(), colonnes(cycle.variantes(compose.getKey())),
                recommandes(cycle, compose.getKey()))).toList();
    }

    /** Mets recommandés d'un repas, dans l'ordre servi. */
    public static List<UUID> recommandes(CycleMenus cycle, RepasDuCycle repasDuCycle) {
        return cycle.repas().getOrDefault(repasDuCycle, List.of()).stream().filter(cycle.recommandes(repasDuCycle)::contains)
                .map(RecetteId::valeur).toList();
    }

    public static CycleMenus cycle(CycleMenusJpa ligne, List<RepasCycleJpa> repas, LignesSuivi lignes) {
        Map<Integer, JourneeThematiqueId> exceptions = ligne.exceptions().stream().collect(Collectors.toMap(JourneeExceptionJpa::jour,
                exception -> new JourneeThematiqueId(exception.journeeThematiqueId())));
        Map<RepasDuCycle, List<RecetteId>> composes = composes(repas);
        return new CycleMenus(new CycleId(ligne.id()), new LocataireId(ligne.locataireId()),
                new CycleMenus.Planification(new SiteId(ligne.siteId()), new NomCycle(ligne.nom()), new DureeCycle(ligne.dureeJours()),
                        ligne.debut(), lignee(ligne.lignee())), new CycleMenus.Contenu(EtatCycle.valueOf(ligne.etat()), exceptions, composes,
                new CycleMenus.DetailsRepas(servies(repas), recommandes(repas)), suivi(ligne.suivi(), lignes)));
    }

    /**
     * Menus du cycle (projection des requêtes, ADR 0003), son site et les règles figées à son approbation (VF-90), sans reconstruire
     * l'agrégat.
     */
    public static MenusDuCycleVue menus(CycleMenusJpa ligne, List<RepasCycleJpa> repas, List<RegleFigeeJpa> regles) {
        return new MenusDuCycleVue(new SiteId(ligne.siteId()), new MenusCycle(new DureeCycle(ligne.dureeJours()),
                ligne.exceptions().stream().map(JourneeExceptionJpa::jour).collect(Collectors.toSet()), new TreeMap<>(composes(repas)),
                servies(repas)), ligne.debut(), reglesFigees(ligne.suivi(), regles));
    }

    private static Optional<ReglesFigees> reglesFigees(CycleMenusJpa.Suivi suivi, List<RegleFigeeJpa> regles) {
        return suivi.reglesFigeesLe().map(le -> new ReglesFigees(le, regles.stream().map(ReglePersistanceMappeur::figee).toList()));
    }

    /** Mets recommandés des repas composés (VF-90) ; un repas sans mets recommandé n'y figure pas. */
    private static Map<RepasDuCycle, Set<RecetteId>> recommandes(List<RepasCycleJpa> repas) {
        return repas.stream().filter(compose -> !compose.recommandes().isEmpty())
                .collect(Collectors.toMap(compose -> new RepasDuCycle(compose.jour(), new TypeRepasId(compose.typeRepasId())),
                        compose -> compose.recommandes().stream().map(RecetteId::new).collect(Collectors.toSet())));
    }

    /** Variantes servies des repas composés (VF-89) ; un repas sans variante n'y figure pas. */
    private static Map<RepasDuCycle, VariantesRepas> servies(List<RepasCycleJpa> repas) {
        Map<RepasDuCycle, VariantesRepas> servies = new HashMap<>();
        repas.forEach(compose -> {
            VariantesRepas variantes = variantes(compose.variantes());
            if (!variantes.estVide()) {
                servies.put(new RepasDuCycle(compose.jour(), new TypeRepasId(compose.typeRepasId())), variantes);
            }
        });
        return servies;
    }

    /** Variantes d'un repas telles qu'elles s'enregistrent : par mets puis par rang croissants. */
    public static VariantesColonnesJpa colonnes(VariantesRepas variantes) {
        List<UUID> recettes = new ArrayList<>();
        List<Integer> rangs = new ArrayList<>();
        List<UUID> denrees = new ArrayList<>();
        variantes.parMets().entrySet().stream().sorted(Map.Entry.comparingByKey(Comparator.comparing(RecetteId::valeur)))
                .forEach(servie -> servie.getValue().choix().forEach((rang, denree) -> {
                    recettes.add(servie.getKey().valeur());
                    rangs.add(rang);
                    denrees.add(denree);
                }));
        return new VariantesColonnesJpa(recettes, rangs, denrees);
    }

    /** Variantes d'un repas relues de leurs colonnes. */
    public static VariantesRepas variantes(VariantesColonnesJpa colonnes) {
        return new VariantesRepas(parMets(colonnes).entrySet().stream().collect(Collectors.toMap(servie -> new RecetteId(servie.getKey()),
                servie -> new VarianteServie(new TreeMap<>(servie.getValue())))));
    }

    /** Variantes d'un repas par mets (rang → denrée), pour les vues. */
    public static Map<UUID, Map<Integer, UUID>> parMets(VariantesColonnesJpa colonnes) {
        Map<UUID, Map<Integer, UUID>> parMets = new HashMap<>();
        for (int indice = 0; indice < colonnes.recettes().size(); indice++) {
            parMets.computeIfAbsent(colonnes.recettes().get(indice), mets -> new TreeMap<>())
                    .put(colonnes.rangs().get(indice), colonnes.denrees().get(indice));
        }
        return parMets;
    }

    private static Map<RepasDuCycle, List<RecetteId>> composes(List<RepasCycleJpa> repas) {
        return repas.stream().collect(Collectors.toMap(compose -> new RepasDuCycle(compose.jour(), new TypeRepasId(compose.typeRepasId())),
                compose -> compose.choix().stream().map(RecetteId::new).toList()));
    }

    private static CycleMenus.Suivi suivi(CycleMenusJpa.Suivi suivi, LignesSuivi lignes) {
        Revision revision = new Revision(new VersionAgregat(suivi.version()),
                suivi.modification().map(modification -> new Acteur(modification.par())),
                suivi.modification().map(CycleMenusJpa.Evenement::le).orElse(Instant.EPOCH));
        Map<RepasDuCycle, Commentaire> cellules = lignes.commentaires().stream().map(CommentaireCelluleJpa::cellule)
                .collect(Collectors.toMap(cellule -> new RepasDuCycle(cellule.jour(), new TypeRepasId(cellule.typeRepasId())),
                        cellule -> new Commentaire(cellule.commentaire())));
        return new CycleMenus.Suivi(revision, new Validation(suivi.soumission().map(MenuPersistanceMappeur::evenement),
                suivi.decision().map(MenuPersistanceMappeur::evenement), suivi.commentaireRetour().map(Commentaire::new), cellules,
                reglesFigees(suivi, lignes.regles())));
    }

    private static CycleMenusJpa.Evenement evenement(Acte evenement) {
        return new CycleMenusJpa.Evenement(evenement.par().sujet(), evenement.le());
    }

    private static Acte evenement(CycleMenusJpa.Evenement evenement) {
        return new Acte(new Acteur(evenement.par()), evenement.le());
    }

    public static CycleVue vue(CycleMenusJpa ligne) {
        return new CycleVue(ligne.id(), ligne.siteId(), ligne.nom(), ligne.dureeJours(), ligne.debut(), ligne.etat(),
                ligne.lignee().numero());
    }

    /** Détail du cycle ; {@code suivante} : sa nouvelle version, s'il en a une (VF-90). */
    public static CycleDetailVue detail(CycleMenusJpa ligne, List<RepasCycleJpa> repas, List<CommentaireCelluleJpa> commentaires,
                                        Optional<UUID> suivante) {
        CycleMenusJpa.Suivi suivi = ligne.suivi();
        CycleMenusJpa.Lignee lignee = ligne.lignee();
        return new CycleDetailVue(vue(ligne), ligne.exceptions().stream()
                .map(exception -> new JourneeExceptionVue(exception.jour(), exception.journeeThematiqueId()))
                .sorted(Comparator.comparingInt(JourneeExceptionVue::jour)).toList(), suivi.version(),
                repas.stream().map(compose -> new CycleDetailVue.RepasVue(compose.jour(), compose.typeRepasId(), compose.choix(),
                        parMets(compose.variantes()), Set.copyOf(compose.recommandes()))).toList(),
                new CycleDetailVue.ValidationVue(suivi.soumission().map(CycleMenusJpa.Evenement::par),
                        suivi.soumission().map(CycleMenusJpa.Evenement::le), suivi.decision().map(CycleMenusJpa.Evenement::par),
                        suivi.decision().map(CycleMenusJpa.Evenement::le), suivi.commentaireRetour()),
                new CycleDetailVue.SuiviVue(new CycleDetailVue.LigneeVue(lignee.numero(), lignee.precedente(),
                        lignee.creation().map(CycleMenusJpa.Evenement::par), lignee.creation().map(CycleMenusJpa.Evenement::le), suivante),
                        commentaires.stream().map(CommentaireCelluleJpa::cellule).map(cellule -> new CycleDetailVue.CommentaireCelluleVue(
                                cellule.jour(), cellule.typeRepasId(), cellule.commentaire())).toList(), suivi.reglesFigeesLe()));
    }
}
