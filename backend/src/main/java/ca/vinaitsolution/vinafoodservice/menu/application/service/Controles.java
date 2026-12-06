package ca.vinaitsolution.vinafoodservice.menu.application.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.port.ClassementsLecture;
import ca.vinaitsolution.vinafoodservice.menu.application.port.CoutsMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.port.MetsMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.port.ReglesLecture;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ClassementVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CoutMetsVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MenusDuCycleVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MetsVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.service.ControleCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CaracteristiquesMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.FamilleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.FamillesDuMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.IntervalleMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PopularitesCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RapportControle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RegleAppliquee;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypePlatId;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Contrôle des menus d'un cycle par les règles actives du tenant (VF-08, CA-6 à CA-11) : réunit les caractéristiques de ses mets —
 * type de plat du bottin, familles du classement, intervalle de coût au site et à la date (seulement si une règle l'exige) — puis
 * applique les stratégies. Tout est lu par des ports de lecture (ADR 0003) : la requête des contrôles ne charge aucun agrégat, et la
 * soumission (commande) lui passe les menus de son agrégat. Un mets sans version active n'a aucune caractéristique. La popularité
 * prévue des repas (VF-17) n'est demandée à la prévision que si une règle la lit.
 */
public record Controles(ReglesLecture regles, ClassementsLecture classements, MetsMenu mets, Chiffres chiffres, ControleCycle controle) {

    /** Ce que les règles chiffrent hors du menu : le coût des mets au site (ADR 0121) et la popularité prévue des repas (VF-17). */
    public record Chiffres(CoutsMenu couts, PopularitesDuCycle popularites) {
    }

    public RapportControle rapport(LocataireId locataire, MenusDuCycleVue cycle, LocalDate date) {
        List<RegleAppliquee> appliquees = regles.actives(locataire);
        Set<RecetteId> servis = cycle.menus().mets();
        if (appliquees.isEmpty() || servis.isEmpty()) {
            return controle.controler(appliquees, cycle.menus(), Map.of());
        }
        Map<RecetteId, MetsVue> actifs = mets.actifs(locataire, servis);
        Map<RecetteId, FamillesDuMets> classes = classements.familles(locataire, servis).stream()
                .collect(Collectors.toMap(classement -> new RecetteId(classement.recetteId()), Controles::familles));
        Map<RecetteId, CoutMetsVue> coutsLus = controle.exigeCouts(appliquees)
                ? chiffres.couts().couts(locataire, cycle.site(), date, servis) : Map.of();
        Map<RecetteId, CaracteristiquesMets> caracteristiques = servis.stream().collect(Collectors.toMap(Function.identity(),
                recette -> caracteristiques(Optional.ofNullable(actifs.get(recette)),
                        classes.getOrDefault(recette, FamillesDuMets.AUCUNE), Optional.ofNullable(coutsLus.get(recette)))));
        PopularitesCycle popularites = controle.exigePopularites(appliquees) ? popularites(locataire, cycle, date, types(actifs))
                : PopularitesCycle.AUCUNE;
        return controle.controler(appliquees, cycle.menus(), caracteristiques, popularites);
    }

    /** Popularité prévue des repas (VF-17), lue seulement si une règle active la lit. */
    private PopularitesCycle popularites(LocataireId locataire, MenusDuCycleVue cycle, LocalDate date, Map<RecetteId, TypePlatId> types) {
        return PopularitesDuCycle.domaine(cycle, chiffres.popularites().lire(locataire, cycle, date, types), types);
    }

    /** Type de plat des mets actifs qui en ont un. */
    public static Map<RecetteId, TypePlatId> types(Map<RecetteId, MetsVue> actifs) {
        return actifs.entrySet().stream().filter(actif -> actif.getValue().typePlatId() != null)
                .collect(Collectors.toMap(Map.Entry::getKey, actif -> new TypePlatId(actif.getValue().typePlatId())));
    }

    private static FamillesDuMets familles(ClassementVue classement) {
        return new FamillesDuMets(classement.familles().stream().map(FamilleId::new).collect(Collectors.toSet()));
    }

    private static CaracteristiquesMets caracteristiques(Optional<MetsVue> actif, FamillesDuMets familles, Optional<CoutMetsVue> cout) {
        return new CaracteristiquesMets(actif.flatMap(vue -> Optional.ofNullable(vue.typePlatId())).map(TypePlatId::new), familles,
                cout.flatMap(CoutMetsVue::intervalle).flatMap(IntervalleMets::deNom));
    }
}
