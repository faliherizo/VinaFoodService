package ca.vinaitsolution.vinafoodservice.menu.domaine.politique;

import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CoutConvive;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CoutMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MontantPrevu;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Ponderation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasAChiffrer;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepartitionObservee;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypePlatId;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Popularité observée (VF-89, ADR 0204, suite de l'ADR 0121) : la part d'un mets est la part prévue de son type de plat partagée
 * également entre les mets de ce type au repas, ramenée à un tout (règle de l'ADR 0170) ; le coût par convive est la somme des coûts par
 * portion ainsi pondérés. Si la popularité du repas n'est pas estimée, si un choix n'a pas de type ou si un seul type est offert, le
 * repas revient aux parts égales (repli publié). La part d'un mets sans coût n'est jamais redistribuée : le montant reste un minimum.
 */
public final class PolitiqueCoutConvivePopularite implements PolitiqueCoutConvive {

    public static final String CODE = "popularite-observee";

    private final PolitiqueCoutConvivePartsEgales repli = new PolitiqueCoutConvivePartsEgales();

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public boolean litPopularite() {
        return true;
    }

    @Override
    public CoutConvive coutParConvive(RepasAChiffrer repas) {
        Map<RecetteId, TypePlatId> types = new HashMap<>();
        repas.choix().forEach(choix -> choix.type().ifPresent(type -> types.put(choix.recette(), type)));
        Optional<Map<RecetteId, BigDecimal>> parts = repas.partsPrevues()
                .flatMap(prevues -> RepartitionObservee.ponderer(repas.recettes(), types, prevues));
        return parts.map(observees -> ponderer(repas, observees)).orElseGet(() -> repli.coutParConvive(repas));
    }

    private static CoutConvive ponderer(RepasAChiffrer repas, Map<RecetteId, BigDecimal> parts) {
        BigDecimal somme = BigDecimal.ZERO;
        boolean estPartiel = false;
        for (RepasAChiffrer.Choix choix : repas.choix()) {
            BigDecimal part = parts.get(choix.recette());
            somme = somme.add(choix.cout().map(cout -> cout.coutParPortion().multiply(part)).orElse(BigDecimal.ZERO));
            estPartiel |= choix.cout().map(CoutMets::estPartiel).orElse(true);
        }
        List<BigDecimal> ordonnees = repas.recettes().stream().map(parts::get).toList();
        return new CoutConvive(new MontantPrevu(somme, estPartiel), ordonnees, Ponderation.POPULARITE);
    }
}
