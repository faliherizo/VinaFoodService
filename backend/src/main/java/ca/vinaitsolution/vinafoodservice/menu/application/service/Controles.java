package ca.vinaitsolution.vinafoodservice.menu.application.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.port.ClassementsLecture;
import ca.vinaitsolution.vinafoodservice.menu.application.port.CoutsMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.port.MetsMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ClassementVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CoutMetsVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MenusDuCycleVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MetsVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.service.AdmissionRegles;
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
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Contrôle des menus d'un cycle par ses règles (VF-08, CA-6 à CA-11) — figées à son approbation, sinon les règles actives qui visent
 * son site (VF-90, {@link ReglesApplicables}) : réunit les caractéristiques de ses mets —
 * type de plat du bottin, familles du classement, intervalle de coût au site et à la date (seulement si une règle l'exige) — puis
 * applique les stratégies. Tout est lu par des ports de lecture (ADR 0003) : la requête des contrôles ne charge aucun agrégat, et la
 * soumission (commande) lui passe les menus de son agrégat. Un mets sans version active n'a aucune caractéristique. La popularité
 * prévue des repas (VF-17) n'est demandée à la prévision que si une règle la lit.
 */
public record Controles(ReglesApplicables regles, ClassementsLecture classements, MetsMenu mets, Chiffres chiffres, ControleCycle controle) {

    /** Ce que les règles chiffrent hors du menu : le coût des mets au site (ADR 0121) et la popularité prévue des repas (VF-17). */
    public record Chiffres(CoutsMenu couts, PopularitesDuCycle popularites) {
    }

    public RapportControle rapport(LocataireId locataire, MenusDuCycleVue cycle, LocalDate date) {
        List<RegleAppliquee> appliquees = regles.pour(locataire, cycle);
        Set<RecetteId> servis = cycle.menus().mets();
        if (appliquees.isEmpty() || servis.isEmpty()) {
            return controle.controler(appliquees, cycle.menus(), Map.of());
        }
        Lus lus = lire(locataire, cycle, date, new Demande(appliquees, servis));
        return controle.controler(appliquees, cycle.menus(), lus.caracteristiques(), lus.popularites());
    }

    /**
     * Admission d'un changement des menus du cycle par ses règles (VF-19, ADR 0143) : caractéristiques des mets du cycle et
     * des mets {@code autres} (candidats, surplus), lues une fois ; sans règle active, tout est admis sans rien lire.
     */
    public AdmissionRegles admission(LocataireId locataire, MenusDuCycleVue cycle, LocalDate date, Set<RecetteId> autres) {
        List<RegleAppliquee> appliquees = regles.pour(locataire, cycle);
        if (appliquees.isEmpty()) {
            return new AdmissionRegles(controle, List.of(), Map.of(), new AdmissionRegles.Etat(cycle.menus(), PopularitesCycle.AUCUNE));
        }
        Set<RecetteId> connus = new HashSet<>(cycle.menus().mets());
        connus.addAll(autres);
        Lus lus = lire(locataire, cycle, date, new Demande(appliquees, connus));
        return new AdmissionRegles(controle, appliquees, lus.caracteristiques(), new AdmissionRegles.Etat(cycle.menus(), lus.popularites()));
    }

    /** Règles actives et mets dont on lit les caractéristiques. */
    private record Demande(List<RegleAppliquee> regles, Set<RecetteId> mets) {
    }

    /** Caractéristiques des mets et popularité prévue des repas (lue seulement si une règle la lit). */
    private record Lus(Map<RecetteId, CaracteristiquesMets> caracteristiques, PopularitesCycle popularites) {
    }

    private Lus lire(LocataireId locataire, MenusDuCycleVue cycle, LocalDate date, Demande demande) {
        Map<RecetteId, MetsVue> actifs = mets.actifs(locataire, demande.mets());
        Map<RecetteId, FamillesDuMets> classes = classements.familles(locataire, demande.mets()).stream()
                .collect(Collectors.toMap(classement -> new RecetteId(classement.recetteId()), Controles::familles));
        Map<RecetteId, CoutMetsVue> coutsLus = controle.exigeCouts(demande.regles())
                ? chiffres.couts().couts(locataire, cycle.site(), date, demande.mets()) : Map.of();
        Map<RecetteId, CaracteristiquesMets> caracteristiques = demande.mets().stream().collect(Collectors.toMap(Function.identity(),
                recette -> caracteristiques(Optional.ofNullable(actifs.get(recette)),
                        classes.getOrDefault(recette, FamillesDuMets.AUCUNE), Optional.ofNullable(coutsLus.get(recette)))));
        PopularitesCycle popularites = controle.exigePopularites(demande.regles())
                ? popularites(locataire, cycle, date, types(actifs)) : PopularitesCycle.AUCUNE;
        return new Lus(caracteristiques, popularites);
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
