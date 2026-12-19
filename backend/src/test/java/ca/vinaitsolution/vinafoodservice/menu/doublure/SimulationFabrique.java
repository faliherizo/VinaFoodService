package ca.vinaitsolution.vinafoodservice.menu.doublure;

import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.DonneesSimulation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Horizon;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.IngredientParPortion;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MenusCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PresencesPrevues;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepartitionObservee;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDuCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TauxPertes;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypeRepasId;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Jeu d'essai de la simulation (VF-20, valeurs FICTIVES) : cycle de 7 jours commencé le {@link #DEBUT}, période de 2 jours.
 * <ul>
 *   <li>dîner du jour 1 : {@link #POULET} et {@link #RIZ} ; dîner du jour 2 : {@link #POULET} ; 10 puis 20 présences prévues ;</li>
 *   <li>poulet : 0,2 kg de {@link #VOLAILLE} par portion à 5 $/kg (1 $ la portion) ; riz : 0,1 kg de {@link #GRAIN} à 2 $/kg
 *   (0,20 $) ; {@link #SAUTE} (proposé) : 0,1 kg de grain et 0,1 l de {@link #LAIT} à 1 $/l (0,30 $) ;</li>
 *   <li>stock : 2 kg de volaille ; pertes : 10 % du poulet, 5 % au site.</li>
 * </ul>
 */
public final class SimulationFabrique {

    public static final LocalDate DEBUT = LocalDate.of(2026, 12, 7);
    public static final TypeRepasId DINER = new TypeRepasId(UUID.fromString("00000000-0000-4000-8000-0000000000d1"));
    public static final RecetteId POULET = new RecetteId(UUID.fromString("00000000-0000-4000-8000-0000000000a1"));
    public static final RecetteId RIZ = new RecetteId(UUID.fromString("00000000-0000-4000-8000-0000000000a2"));
    public static final RecetteId SAUTE = new RecetteId(UUID.fromString("00000000-0000-4000-8000-0000000000a3"));
    public static final UUID VOLAILLE = UUID.fromString("00000000-0000-4000-8000-0000000000b1");
    public static final UUID GRAIN = UUID.fromString("00000000-0000-4000-8000-0000000000b2");
    public static final UUID LAIT = UUID.fromString("00000000-0000-4000-8000-0000000000b3");
    public static final UUID CONTINGENT = UUID.fromString("00000000-0000-4000-8000-0000000000c1");
    public static final RepasDuCycle DINER_1 = new RepasDuCycle(1, DINER);
    public static final RepasDuCycle DINER_2 = new RepasDuCycle(2, DINER);

    private SimulationFabrique() {
    }

    public static MenusCycle menus() {
        return CompositionFabrique.menus(7, Map.of(DINER_1, List.of(POULET, RIZ), DINER_2, List.of(POULET)));
    }

    public static IngredientParPortion ingredient(UUID denree, String quantite, String coutUnitaire) {
        return new IngredientParPortion(denree, Optional.ofNullable(quantite).map(BigDecimal::new),
                Optional.ofNullable(coutUnitaire).map(BigDecimal::new));
    }

    public static Map<RecetteId, List<IngredientParPortion>> mets() {
        Map<RecetteId, List<IngredientParPortion>> mets = new HashMap<>();
        mets.put(POULET, List.of(ingredient(VOLAILLE, "0.2", "5")));
        mets.put(RIZ, List.of(ingredient(GRAIN, "0.1", "2")));
        mets.put(SAUTE, List.of(ingredient(GRAIN, "0.1", "2"), ingredient(LAIT, "0.1", "1")));
        return mets;
    }

    public static PresencesPrevues presences() {
        return new PresencesPrevues(Map.of(new PresencesPrevues.RepasPrevu(DEBUT, DINER), 10,
                new PresencesPrevues.RepasPrevu(DEBUT.plusDays(1), DINER), 20), Map.of(DEBUT, Map.of(CONTINGENT, 8)));
    }

    public static TauxPertes pertes() {
        return new TauxPertes(Map.of(POULET, new BigDecimal("0.1")), new BigDecimal("0.05"));
    }

    public static DonneesSimulation donnees() {
        return donnees(mets());
    }

    public static DonneesSimulation donnees(Map<RecetteId, List<IngredientParPortion>> mets) {
        return new DonneesSimulation(new DonneesSimulation.Cycle(menus(), DEBUT, new Horizon(DEBUT, 2)), presences(), mets,
                Map.of(VOLAILLE, new BigDecimal("2")), pertes(), RepartitionObservee.aucune());
    }
}
