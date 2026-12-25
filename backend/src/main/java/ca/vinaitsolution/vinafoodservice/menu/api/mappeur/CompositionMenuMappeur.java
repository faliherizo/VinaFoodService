package ca.vinaitsolution.vinafoodservice.menu.api.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.AccordReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.ControlesReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.MetsReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.MetsServiReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.ModificationMenuReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.ParametresRegleReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.ReferenceMenuReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.ReferencesMenuReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.RegleReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.RepasReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.StrategieReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.ValidationReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.VarianteServieDemande;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.ComposerRepasCommande;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CycleDetailVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.HistoriqueCycleVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MetsClasseVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MetsVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ModificationMenuVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.RapportControleVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ReferenceMenuVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ReferencesMenuVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.RegleVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.StrategieVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.BornesSeuil;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Facteur;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.FamilleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Parametre;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ParametresRegle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ResultatRegle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypePlatId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypeRepasId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Violation;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Vues de la composition des menus (VF-08) → réponses HTTP ; une valeur facultative absente devient {@code null}. */
public final class CompositionMenuMappeur {

    private CompositionMenuMappeur() {
    }

    public static RepasReponse repas(CycleDetailVue.RepasVue vue, Map<UUID, MetsVue> actifs) {
        return new RepasReponse(vue.jour(), vue.typeRepasId(), vue.choix().stream().map(id -> Optional.ofNullable(actifs.get(id))
                .map(mets -> new MetsServiReponse(id, mets.nom(), mets.typePlatId(), true))
                .orElseGet(() -> new MetsServiReponse(id, null, null, false))).toList(), CoutMenuMappeur.variantes(vue.variantes()),
                vue.choix().stream().filter(vue.recommandes()::contains).toList());
    }

    /** Variantes saisies d'un repas (VF-89) ; absentes : chaque mets selon sa composition prévue. Un élément nul reste nul pour être nommé. */
    public static List<ComposerRepasCommande.VarianteSaisie> variantesSaisies(List<VarianteServieDemande> variantes) {
        return Optional.ofNullable(variantes).orElse(List.of()).stream()
                .map(variante -> variante == null ? null : new ComposerRepasCommande.VarianteSaisie(variante.recetteId(),
                        variante.substitutions() == null ? null : variante.substitutions().stream()
                                .map(sub -> sub == null ? null : new ComposerRepasCommande.SubstitutionSaisie(sub.rang(), sub.denreeId()))
                                .toList()))
                .toList();
    }

    /** Validation du cycle ; chaque personne est nommée par son nom affiché quand l'annuaire la connaît (VF-90). */
    public static ValidationReponse validation(CycleDetailVue.ValidationVue vue, List<CycleDetailVue.CommentaireCelluleVue> cellules,
                                               Map<String, String> noms) {
        return new ValidationReponse(vue.soumisPar().orElse(null), vue.soumisPar().map(noms::get).orElse(null),
                vue.soumisLe().orElse(null), vue.decidePar().orElse(null), vue.decidePar().map(noms::get).orElse(null),
                vue.decideLe().orElse(null), vue.commentaire().orElse(null), cellules.stream()
                .map(cellule -> new ValidationReponse.CommentaireCelluleReponse(cellule.jour(), cellule.typeRepasId(),
                        cellule.commentaire())).toList());
    }

    public static ReferencesMenuReponse references(ReferencesMenuVue vue) {
        return new ReferencesMenuReponse(references(vue.typesRepas()), references(vue.familles()), references(vue.typesPlat()),
                references(vue.typesSite()));
    }

    private static List<ReferenceMenuReponse> references(List<ReferenceMenuVue> vues) {
        return vues.stream().map(vue -> new ReferenceMenuReponse(vue.id(), vue.code(), vue.libelles(), vue.estEnVigueur())).toList();
    }

    public static PageReponse<MetsReponse> mets(Page<MetsClasseVue> page) {
        return new PageReponse<>(page.elements().stream().map(vue -> new MetsReponse(vue.mets().id(), vue.mets().nom(),
                vue.mets().typePlatId(), vue.familles().stream().sorted().toList(), vue.version())).toList(), page.page(), page.taille(),
                page.total(), page.totalPages());
    }

    public static StrategieReponse strategie(StrategieVue vue) {
        return new StrategieReponse(vue.code(), noms(vue.parametres()), noms(vue.parametresExiges()),
                vue.seuil().map(BornesSeuil::minimum).orElse(null), vue.seuil().map(BornesSeuil::maximum).orElse(null));
    }

    private static List<String> noms(Collection<Parametre> parametres) {
        return parametres.stream().sorted().map(Parametre::name).toList();
    }

    public static RegleReponse regle(RegleVue vue) {
        ParametresRegle parametres = vue.parametres();
        return new RegleReponse(vue.id(), vue.strategie(), new ParametresRegleReponse(
                parametres.familles().stream().map(FamilleId::valeur).sorted().toList(),
                parametres.accords().stream().map(accord -> new AccordReponse(accord.premiere().valeur(), accord.seconde().valeur()))
                        .toList(), parametres.seuil().orElse(null),
                parametres.typesRepas().stream().map(TypeRepasId::valeur).sorted().toList(),
                parametres.typesPlat().stream().map(TypePlatId::valeur).sorted().toList()),
                vue.severite().name(), vue.estActive(), vue.version(), vue.typeSiteId().orElse(null));
    }

    public static ControlesReponse controles(RapportControleVue vue) {
        return new ControlesReponse(vue.date(), vue.rapport().estBloquant(),
                vue.rapport().resultats().stream().map(CompositionMenuMappeur::resultat).toList(), vue.reglesFigeesLe().orElse(null));
    }

    private static ControlesReponse.Regle resultat(ResultatRegle resultat) {
        return new ControlesReponse.Regle(resultat.regle().id().valeur(), resultat.regle().strategie().valeur(),
                resultat.regle().severite().name(), resultat.statut().name(),
                resultat.violations().stream().map(CompositionMenuMappeur::violation).toList(), facteurs(resultat.facteurs()));
    }

    private static ControlesReponse.Violation violation(Violation violation) {
        return new ControlesReponse.Violation(violation.repas().jour(), violation.repas().typeRepas().valeur(),
                violation.mets().stream().map(RecetteId::valeur).toList(),
                facteurs(violation.facteurs()));
    }

    private static List<ControlesReponse.FacteurViolation> facteurs(List<Facteur> facteurs) {
        return facteurs.stream().map(facteur -> new ControlesReponse.FacteurViolation(facteur.code(), facteur.valeur())).toList();
    }

    /** Page de l'historique ; chaque auteur est nommé par son nom affiché quand l'annuaire le connaît (VF-90). */
    public static PageReponse<ModificationMenuReponse> modifications(HistoriqueCycleVue historique) {
        Page<ModificationMenuVue> page = historique.page();
        return new PageReponse<>(page.elements().stream().map(vue -> new ModificationMenuReponse(vue.jour(), vue.typeRepasId(),
                vue.choix().avant(), vue.choix().apres(), CoutMenuMappeur.variantes(vue.choix().variantesAvant()),
                CoutMenuMappeur.variantes(vue.choix().variantesApres()),
                vue.choix().avant().stream().filter(vue.choix().recommandesEcartes()::contains).toList(), vue.motif().orElse(null),
                vue.auteur(), historique.noms().get(vue.auteur()), vue.le())).toList(), page.page(), page.taille(), page.total(),
                page.totalPages());
    }
}
