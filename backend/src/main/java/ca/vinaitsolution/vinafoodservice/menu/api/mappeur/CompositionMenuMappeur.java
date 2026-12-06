package ca.vinaitsolution.vinafoodservice.menu.api.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.AccordReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.ControlesReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.CoutPrevisionnelReponse;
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
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CoutPrevisionnelVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CycleDetailVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MetsClasseVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MetsVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ModificationMenuVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.RapportControleVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ReferenceMenuVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ReferencesMenuVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.RegleVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.StrategieVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.BornesSeuil;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CoutPrevisionnel;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Facteur;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.FamilleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MontantPrevu;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Parametre;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ParametresRegle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ResultatRegle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypePlatId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypeRepasId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Violation;

import java.util.Collection;
import java.util.Comparator;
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
                .orElseGet(() -> new MetsServiReponse(id, null, null, false))).toList());
    }

    public static ValidationReponse validation(CycleDetailVue.ValidationVue vue) {
        return new ValidationReponse(vue.soumisPar().orElse(null), vue.soumisLe().orElse(null), vue.decidePar().orElse(null),
                vue.decideLe().orElse(null), vue.commentaire().orElse(null));
    }

    public static ReferencesMenuReponse references(ReferencesMenuVue vue) {
        return new ReferencesMenuReponse(references(vue.typesRepas()), references(vue.familles()), references(vue.typesPlat()));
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
                vue.severite().name(), vue.estActive(), vue.version());
    }

    public static ControlesReponse controles(RapportControleVue vue) {
        return new ControlesReponse(vue.date(), vue.rapport().estBloquant(),
                vue.rapport().resultats().stream().map(CompositionMenuMappeur::resultat).toList());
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

    public static CoutPrevisionnelReponse cout(CoutPrevisionnelVue vue) {
        CoutPrevisionnel cout = vue.cout();
        MontantPrevu moyenne = cout.moyenneParJour(vue.menus().duree());
        List<CoutPrevisionnelReponse.Jour> jours = cout.jours().entrySet().stream()
                .map(jour -> new CoutPrevisionnelReponse.Jour(jour.getKey(), jour.getValue().arrondi(), jour.getValue().estPartiel(),
                        cout.repasDuJour(jour.getKey()).stream().map(repas -> new CoutPrevisionnelReponse.Repas(
                                repas.typeRepas().valeur(), cout.repas().get(repas).arrondi(), cout.repas().get(repas).estPartiel()))
                                .toList())).toList();
        List<CoutPrevisionnelReponse.Mets> mets = vue.couts().entrySet().stream()
                .map(entree -> new CoutPrevisionnelReponse.Mets(entree.getKey().valeur(), entree.getValue().coutParPortion(),
                        entree.getValue().estPartiel()))
                .sorted(Comparator.comparing(CoutPrevisionnelReponse.Mets::recetteId)).toList();
        return new CoutPrevisionnelReponse(vue.date(), vue.regle(), cout.cycle().arrondi(), cout.cycle().estPartiel(),
                moyenne.arrondi(), jours, mets, cout.metsIncomplets().stream().map(RecetteId::valeur).sorted().toList());
    }

    public static PageReponse<ModificationMenuReponse> modifications(Page<ModificationMenuVue> page) {
        return new PageReponse<>(page.elements().stream().map(vue -> new ModificationMenuReponse(vue.jour(), vue.typeRepasId(),
                vue.choix().avant(), vue.choix().apres(), vue.motif().orElse(null), vue.auteur(), vue.le())).toList(), page.page(),
                page.taille(), page.total(), page.totalPages());
    }
}
