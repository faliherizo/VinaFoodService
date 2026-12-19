package ca.vinaitsolution.vinafoodservice.menu.domaine.service;

import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.BesoinDenree;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Bilan;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.DonneesSimulation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.EffetVariation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.EtatSimule;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Indicateur;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.IngredientParPortion;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasCalcule;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDate;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ResultatSimulation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Variation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Variations;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Simulation d'un scénario de menus et de production (VF-20, EF-28 ; ADR 0104, 0151) : calcul pur et déterministe sur les données
 * lues. Le bilan de référence est celui du cycle tel qu'il est ; chaque variation s'applique ensuite dans son ordre, et son effet
 * sur chaque indicateur est l'écart entre le bilan qui la suit et celui qui la précède (attribution séquentielle) : les effets
 * s'additionnent exactement en l'écart du scénario. Portions d'un mets : présences du repas × part du mets parmi les choix (popularité
 * observée, sinon parts égales ; sauf part fixée — ADR 0170) ; besoin d'une denrée : portions × quantité par portion ; coût : au coût unitaire de l'offre retenue,
 * multiplié par la variation de son prix ; pertes attendues : portions × taux de pertes observé.
 */
public final class SimulateurScenario {

    public ResultatSimulation simuler(DonneesSimulation donnees, Variations variations) {
        EtatSimule etat = EtatSimule.initial(donnees.cycle());
        Bilan reference = bilan(donnees, etat);
        Bilan precedent = reference;
        List<EffetVariation> effets = new ArrayList<>();
        for (Variation variation : variations.liste()) {
            etat = etat.avec(variation);
            Bilan suivant = bilan(donnees, etat);
            effets.add(new EffetVariation(effets.size() + 1, variation, suivant.repasTouches(precedent), suivant.ecart(precedent)));
            precedent = suivant;
        }
        return new ResultatSimulation(reference, precedent, effets);
    }

    private static Bilan bilan(DonneesSimulation donnees, EtatSimule etat) {
        Cumul cumul = new Cumul(donnees, etat);
        etat.choix().forEach(cumul::repas);
        return cumul.bilan();
    }

    /** Sommes exactes d'un état, repas par repas ; arrondies une seule fois au bilan. */
    private static final class Cumul {

        private final DonneesSimulation donnees;
        private final EtatSimule etat;
        private final Map<RecetteId, BigDecimal> portions = new HashMap<>();
        private final Map<UUID, BigDecimal> besoins = new HashMap<>();
        private final Map<UUID, BigDecimal> coutsUnitaires = new HashMap<>();
        private final Map<RepasDate, RepasCalcule> repas = new HashMap<>();
        private BigDecimal couverts = BigDecimal.ZERO;
        private BigDecimal cout = BigDecimal.ZERO;
        private BigDecimal pertesPortions = BigDecimal.ZERO;
        private BigDecimal pertesValeur = BigDecimal.ZERO;
        private boolean coutPartiel;

        Cumul(DonneesSimulation donnees, EtatSimule etat) {
            this.donnees = donnees;
            this.etat = etat;
        }

        void repas(RepasDate repasDate, List<RecetteId> choix) {
            int presences = etat.presences(repasDate, donnees.presences());
            Map<RecetteId, BigDecimal> parts = etat.partsDe(choix, donnees.repartition().base(repasDate, choix).parts());
            Map<RecetteId, BigDecimal> servies = new HashMap<>();
            BigDecimal coutRepas = BigDecimal.ZERO;
            for (RecetteId mets : choix) {
                BigDecimal portionsMets = BigDecimal.valueOf(presences).multiply(parts.get(mets));
                servies.put(mets, portionsMets);
                coutRepas = coutRepas.add(mets(mets, portionsMets));
            }
            couverts = couverts.add(BigDecimal.valueOf(presences));
            cout = cout.add(coutRepas);
            repas.put(repasDate, new RepasCalcule(presences, servies, coutRepas));
        }

        /** Cumule un mets servi ; rend son coût exact pour ces portions. */
        private BigDecimal mets(RecetteId mets, BigDecimal portionsMets) {
            portions.merge(mets, portionsMets, BigDecimal::add);
            List<IngredientParPortion> ingredients = donnees.mets().get(mets);
            if (ingredients == null) {
                coutPartiel = true;
                return BigDecimal.ZERO;
            }
            BigDecimal coutPortion = BigDecimal.ZERO;
            for (IngredientParPortion ingredient : ingredients) {
                coutPortion = coutPortion.add(ingredient(ingredient, portionsMets));
            }
            BigDecimal perdues = portionsMets.multiply(donnees.pertes().taux(mets));
            pertesPortions = pertesPortions.add(perdues);
            pertesValeur = pertesValeur.add(perdues.multiply(coutPortion));
            return portionsMets.multiply(coutPortion);
        }

        /** Cumule le besoin de la denrée ; rend le coût d'une portion pour cet ingrédient (zéro s'il n'est pas chiffré). */
        private BigDecimal ingredient(IngredientParPortion ingredient, BigDecimal portionsMets) {
            coutPartiel = coutPartiel || !ingredient.estChiffre();
            if (ingredient.quantite().isEmpty()) {
                return BigDecimal.ZERO;
            }
            BigDecimal quantite = ingredient.quantite().get();
            besoins.merge(ingredient.denree(), portionsMets.multiply(quantite), BigDecimal::add);
            if (ingredient.coutUnitaire().isEmpty()) {
                return BigDecimal.ZERO;
            }
            BigDecimal unitaire = ingredient.coutUnitaire().get().multiply(etat.facteurPrix(ingredient.denree()));
            coutsUnitaires.putIfAbsent(ingredient.denree(), unitaire);
            return quantite.multiply(unitaire);
        }

        Bilan bilan() {
            Map<UUID, BesoinDenree> denrees = new HashMap<>();
            BigDecimal achats = BigDecimal.ZERO;
            boolean achatsPartiels = false;
            for (Map.Entry<UUID, BigDecimal> besoin : besoins.entrySet()) {
                BigDecimal achat = besoin.getValue().subtract(donnees.stock(besoin.getKey())).max(BigDecimal.ZERO);
                denrees.put(besoin.getKey(), BesoinDenree.de(besoin.getValue(), donnees.stock(besoin.getKey())));
                BigDecimal unitaire = coutsUnitaires.get(besoin.getKey());
                achatsPartiels = achatsPartiels || unitaire == null && achat.signum() > 0;
                achats = unitaire == null ? achats : achats.add(achat.multiply(unitaire));
            }
            return new Bilan(indicateurs(achats), new Bilan.Partiel(coutPartiel, achatsPartiels), arrondies(), denrees, repas);
        }

        private Map<Indicateur, BigDecimal> indicateurs(BigDecimal achats) {
            Map<Indicateur, BigDecimal> indicateurs = new EnumMap<>(Indicateur.class);
            indicateurs.put(Indicateur.COUVERTS, couverts);
            indicateurs.put(Indicateur.PORTIONS, portions.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add));
            indicateurs.put(Indicateur.COUT_TOTAL, cout);
            indicateurs.put(Indicateur.COUT_PAR_COUVERT, couverts.signum() == 0 ? BigDecimal.ZERO
                    : cout.divide(couverts, MathContext.DECIMAL128));
            indicateurs.put(Indicateur.ACHATS_VALEUR, achats);
            indicateurs.put(Indicateur.PERTES_PORTIONS, pertesPortions);
            indicateurs.put(Indicateur.PERTES_VALEUR, pertesValeur);
            indicateurs.replaceAll(Indicateur::arrondir);
            return indicateurs;
        }

        private Map<RecetteId, BigDecimal> arrondies() {
            Map<RecetteId, BigDecimal> arrondies = new HashMap<>();
            portions.forEach((mets, valeur) -> arrondies.put(mets, Indicateur.PORTIONS.arrondir(valeur)));
            return arrondies;
        }
    }
}
