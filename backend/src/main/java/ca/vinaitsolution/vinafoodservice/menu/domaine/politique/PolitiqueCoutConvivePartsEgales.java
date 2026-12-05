package ca.vinaitsolution.vinafoodservice.menu.domaine.politique;

import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CoutMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MontantPrevu;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.List;
import java.util.Optional;

/**
 * Parts égales (ADR 0121) : chaque choix du repas est aussi probable ; le coût par convive est la moyenne des coûts par portion des
 * choix. Un choix sans coût ou partiel rend la moyenne partielle (un minimum : le coût inconnu n'y est pas ajouté).
 */
public final class PolitiqueCoutConvivePartsEgales implements PolitiqueCoutConvive {

    public static final String CODE = "parts-egales";

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public MontantPrevu coutParConvive(List<Optional<CoutMets>> choix) {
        if (choix.isEmpty()) {
            return MontantPrevu.NUL;
        }
        BigDecimal somme = choix.stream().flatMap(Optional::stream).map(CoutMets::coutParPortion).reduce(BigDecimal.ZERO, BigDecimal::add);
        boolean estPartiel = choix.stream().anyMatch(cout -> cout.map(CoutMets::estPartiel).orElse(true));
        return new MontantPrevu(somme.divide(BigDecimal.valueOf(choix.size()), MathContext.DECIMAL128), estPartiel);
    }
}
