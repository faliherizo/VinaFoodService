package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.service;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.politique.PolitiqueRepartition;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Besoin;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CompositionRecette;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Contribution;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ConversionsDenree;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.IngredientInconvertible;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.IngredientRecette;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.MenuDuJour;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.RapportBesoins;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.RepasDate;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.RepasPrevu;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SourcesBesoins;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Besoins d'un site sur une période (EF-36) : pour chaque jour, chaque repas du menu approuvé, ses convives prévus répartis entre
 * ses choix par la politique ; chaque portion demande la quantité de l'ingrédient ÷ portions de base, convertie dans l'unité
 * principale. Le besoin net retranche le stock disponible et les quantités en attente. Un seul arrondi, au millième, à la fin.
 */
public class CalculBesoins {

    private final PolitiqueRepartition repartition;

    public CalculBesoins(PolitiqueRepartition repartition) {
        this.repartition = Objects.requireNonNull(repartition, "repartition");
    }

    public RapportBesoins calculer(SourcesBesoins sources) {
        Cumul cumul = new Cumul(sources);
        Set<LocalDate> servis = new LinkedHashSet<>();
        for (MenuDuJour menu : sources.menus()) {
            if (sources.periode().contient(menu.jour()) && servis.add(menu.jour())) {
                menu.repas().forEach(repas -> cumul.repas(menu.jour(), repas));
            }
        }
        List<LocalDate> sansMenu = sources.periode().jours().stream().filter(jour -> !servis.contains(jour)).toList();
        return new RapportBesoins(sources.periode(), repartition.code(), cumul.besoins(),
                new RapportBesoins.Lacunes(sansMenu, cumul.sansPrevision, cumul.introuvables, cumul.inconvertibles));
    }

    private static BigDecimal arrondir(BigDecimal quantite) {
        return quantite.setScale(Besoin.ECHELLE, RoundingMode.HALF_UP);
    }

    /** Portions servies d'une recette, et ce même nombre ÷ ses portions de base. */
    private record Echelle(BigDecimal portions, BigDecimal parPortion) {
    }

    /** Accumulation d'un calcul : quantités et contributions par denrée, lacunes rencontrées. */
    private final class Cumul {

        private final SourcesBesoins sources;
        private final Map<DenreeId, Map<RecetteId, Contribution>> parDenree = new LinkedHashMap<>();
        private final Set<DenreeId> partielles = new LinkedHashSet<>();
        private final List<RepasDate> sansPrevision = new ArrayList<>();
        private final Set<RecetteId> introuvables = new LinkedHashSet<>();
        private final List<IngredientInconvertible> inconvertibles = new ArrayList<>();

        private Cumul(SourcesBesoins sources) {
            this.sources = sources;
        }

        private void repas(LocalDate jour, RepasPrevu repas) {
            if (repas.recettes().isEmpty()) {
                return;
            }
            RepasDate cle = new RepasDate(jour, repas.type());
            Integer presences = sources.presences().get(cle);
            if (presences == null) {
                sansPrevision.add(cle);
                return;
            }
            BigDecimal portions = repartition.portions(presences, repas.recettes().size());
            repas.recettes().forEach(recette -> recette(recette, portions));
        }

        private void recette(RecetteId id, BigDecimal portions) {
            CompositionRecette composition = sources.recettes().compositions().get(id);
            if (composition == null) {
                introuvables.add(id);
                return;
            }
            BigDecimal parPortion = portions.divide(BigDecimal.valueOf(composition.portionsBase()), MathContext.DECIMAL128);
            Echelle echelle = new Echelle(portions, parPortion);
            composition.ingredients().forEach(ingredient -> ingredient(composition.id(), ingredient, echelle));
        }

        private void ingredient(RecetteId recette, IngredientRecette ingredient, Echelle echelle) {
            Optional<BigDecimal> quantite = Optional.ofNullable(sources.recettes().denrees().get(ingredient.denree()))
                    .flatMap(denree -> denree.enUnitePrincipale(ingredient.quantite(), ingredient.unite()));
            if (quantite.isEmpty()) {
                inconvertibles.add(new IngredientInconvertible(recette, ingredient.denree()));
                partielles.add(ingredient.denree());
                return;
            }
            parDenree.computeIfAbsent(ingredient.denree(), cle -> new LinkedHashMap<>())
                    .merge(recette, new Contribution(recette, echelle.portions(), quantite.get().multiply(echelle.parPortion())),
                            (avant, ajout) -> avant.ajouter(ajout.portions(), ajout.quantite()));
        }

        private List<Besoin> besoins() {
            Set<DenreeId> denrees = new LinkedHashSet<>(parDenree.keySet());
            denrees.addAll(partielles);
            return denrees.stream().filter(sources.recettes().denrees()::containsKey).map(this::besoin)
                    .sorted(Comparator.comparing(Besoin::nom).thenComparing(besoin -> besoin.denree().valeur())).toList();
        }

        private Besoin besoin(DenreeId id) {
            ConversionsDenree denree = sources.recettes().denrees().get(id);
            List<Contribution> contributions = parDenree.getOrDefault(id, Map.of()).values().stream()
                    .map(contribution -> new Contribution(contribution.recette(), arrondir(contribution.portions()),
                            arrondir(contribution.quantite()))).toList();
            BigDecimal menus = parDenree.getOrDefault(id, Map.of()).values().stream().map(Contribution::quantite)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            return new Besoin(id, denree.nom(), denree.unitePrincipale(),
                    new Besoin.Quantites(menus, sources.soldes().stock(id), sources.soldes().attendu(id)), contributions,
                    partielles.contains(id));
        }
    }
}
