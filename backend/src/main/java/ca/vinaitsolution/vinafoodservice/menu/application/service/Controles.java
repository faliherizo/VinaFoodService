package ca.vinaitsolution.vinafoodservice.menu.application.service;

import ca.vinaitsolution.vinafoodservice.menu.application.port.CoutsMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.port.MetsMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CoutMetsVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MetsVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.ClassementMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.CycleMenus;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.RegleComposition;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.ClassementMetsRepository;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.RegleCompositionRepository;
import ca.vinaitsolution.vinafoodservice.menu.domaine.service.ControleCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CaracteristiquesMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.FamillesDuMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.IntervalleMets;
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
 * Contrôle d'un cycle par les règles actives du tenant (VF-08, CA-6 à CA-11) : réunit les caractéristiques de ses mets — type de plat
 * du bottin, familles du classement, intervalle de coût au site et à la date (seulement si une règle l'exige) — puis applique les
 * stratégies. Un mets sans version active n'a aucune caractéristique.
 */
public record Controles(RegleCompositionRepository regles, ClassementMetsRepository classements, MetsMenu mets, CoutsMenu couts,
                        ControleCycle controle) {

    public RapportControle rapport(CycleMenus cycle, LocalDate date) {
        List<RegleAppliquee> appliquees = regles.actives(cycle.locataire()).stream().map(RegleComposition::appliquee).toList();
        Set<RecetteId> servis = cycle.menus().mets();
        if (appliquees.isEmpty() || servis.isEmpty()) {
            return controle.controler(appliquees, cycle.menus(), Map.of());
        }
        Map<RecetteId, MetsVue> actifs = mets.actifs(cycle.locataire(), servis);
        Map<RecetteId, ClassementMets> classes = classements.classements(cycle.locataire(), servis);
        Map<RecetteId, CoutMetsVue> chiffres = controle.exigeCouts(appliquees)
                ? couts.couts(cycle.locataire(), cycle.site(), date, servis) : Map.of();
        Map<RecetteId, CaracteristiquesMets> caracteristiques = servis.stream().collect(Collectors.toMap(Function.identity(),
                recette -> caracteristiques(Optional.ofNullable(actifs.get(recette)), Optional.ofNullable(classes.get(recette)),
                        Optional.ofNullable(chiffres.get(recette)))));
        return controle.controler(appliquees, cycle.menus(), caracteristiques);
    }

    private static CaracteristiquesMets caracteristiques(Optional<MetsVue> actif, Optional<ClassementMets> classement,
                                                         Optional<CoutMetsVue> cout) {
        return new CaracteristiquesMets(actif.flatMap(vue -> Optional.ofNullable(vue.typePlatId())).map(TypePlatId::new),
                classement.map(ClassementMets::familles).orElse(FamillesDuMets.AUCUNE),
                cout.flatMap(CoutMetsVue::intervalle).flatMap(IntervalleMets::deNom));
    }
}
