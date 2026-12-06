package ca.vinaitsolution.vinafoodservice.inventaire.domaine.politique;

import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.ImputationLot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.MouvementId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.RaisonImputation;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SoldeLot;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Premier périmé, premier sorti (FEFO, ADR 0132) : la péremption la plus proche d'abord, les lots sans péremption en dernier, puis
 * le plus ancien, puis l'identifiant (ordre total, donc reproductible).
 */
public class PolitiqueConsommationPremierPerime implements PolitiqueConsommationLots {

    private static final Comparator<SoldeLot> ORDRE = Comparator.comparing((SoldeLot solde) -> solde.peremption().orElse(LocalDate.MAX))
            .thenComparing(SoldeLot::creeLe).thenComparing(solde -> solde.lot().valeur());

    @Override
    public List<ImputationLot> consommer(BigDecimal quantite, List<SoldeLot> lots, MouvementId mouvement) {
        List<ImputationLot> imputations = new ArrayList<>();
        BigDecimal reste = quantite;
        for (SoldeLot solde : lots.stream().filter(candidat -> candidat.restant().signum() > 0).sorted(ORDRE).toList()) {
            if (reste.signum() <= 0) {
                break;
            }
            BigDecimal pris = reste.min(solde.restant());
            imputations.add(new ImputationLot(solde.lot(), pris.negate(), RaisonImputation.MOUVEMENT, Optional.of(mouvement)));
            reste = reste.subtract(pris);
        }
        return List.copyOf(imputations);
    }
}
