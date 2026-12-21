package ca.vinaitsolution.vinafoodservice.inventaire.domaine.politique;

import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.LotInsuffisant;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.ImputationLot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.LotId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.MouvementId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PartLot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.RaisonImputation;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SoldeLot;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Lots désignés d'abord, puis la politique configurée (VF-58 ; ADR 0132, ADR 0185) : une sortie de transfert retire d'abord, de chaque
 * lot désigné, la quantité désignée ; le reste suit la politique par défaut (premier périmé, premier sorti) sur les lots restants, puis
 * le stock hors lot. Sans désignation, c'est la politique par défaut seule.
 */
public class PolitiqueConsommationDesignee implements PolitiqueConsommationLots {

    private final List<PartLot> designes;
    private final PolitiqueConsommationLots suite;

    /** @throws IllegalArgumentException si un lot est désigné deux fois */
    public PolitiqueConsommationDesignee(List<PartLot> designes, PolitiqueConsommationLots suite) {
        this.designes = List.copyOf(designes);
        this.suite = Objects.requireNonNull(suite, "suite");
        Set<LotId> vus = new HashSet<>();
        if (!this.designes.stream().allMatch(part -> vus.add(part.lot()))) {
            throw new IllegalArgumentException("un lot n'est désigné qu'une fois par ligne");
        }
    }

    /**
     * @throws LotInsuffisant           si un lot désigné n'est pas en stock pour la quantité désignée
     * @throws IllegalArgumentException si les lots désignés dépassent la quantité sortie
     */
    @Override
    public List<ImputationLot> consommer(BigDecimal quantite, List<SoldeLot> lots, MouvementId mouvement) {
        BigDecimal designe = designes.stream().map(PartLot::quantite).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (designe.compareTo(quantite) > 0) {
            throw new IllegalArgumentException("les lots désignés dépassent la quantité sortie");
        }
        Map<LotId, SoldeLot> soldes = new HashMap<>(lots.stream().collect(Collectors.toMap(SoldeLot::lot, Function.identity())));
        List<ImputationLot> imputations = new ArrayList<>();
        for (PartLot part : designes) {
            SoldeLot solde = Optional.ofNullable(soldes.get(part.lot())).filter(trouve -> trouve.restant().compareTo(part.quantite()) >= 0)
                    .orElseThrow(LotInsuffisant::new);
            imputations.add(new ImputationLot(part.lot(), part.quantite().negate(), RaisonImputation.MOUVEMENT, Optional.of(mouvement)));
            soldes.put(part.lot(), new SoldeLot(solde.lot(), solde.peremption(), solde.creeLe(), solde.restant().subtract(part.quantite())));
        }
        BigDecimal reste = quantite.subtract(designe);
        if (reste.signum() > 0) {
            imputations.addAll(suite.consommer(reste, lots.stream().map(solde -> soldes.get(solde.lot())).toList(), mouvement));
        }
        return List.copyOf(imputations);
    }
}
