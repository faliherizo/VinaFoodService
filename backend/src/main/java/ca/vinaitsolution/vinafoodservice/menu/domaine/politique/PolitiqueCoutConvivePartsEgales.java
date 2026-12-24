package ca.vinaitsolution.vinafoodservice.menu.domaine.politique;

import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CoutConvive;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CoutMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MontantPrevu;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Ponderation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasAChiffrer;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.Collections;
import java.util.List;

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
    public boolean litPopularite() {
        return false;
    }

    @Override
    public CoutConvive coutParConvive(RepasAChiffrer repas) {
        int nombre = repas.choix().size();
        if (nombre == 0) {
            return new CoutConvive(MontantPrevu.NUL, List.of(), Ponderation.PARTS_EGALES);
        }
        BigDecimal somme = repas.choix().stream().flatMap(choix -> choix.cout().stream()).map(CoutMets::coutParPortion)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        boolean estPartiel = repas.choix().stream().anyMatch(choix -> choix.cout().map(CoutMets::estPartiel).orElse(true));
        BigDecimal part = BigDecimal.ONE.divide(BigDecimal.valueOf(nombre), MathContext.DECIMAL128);
        return new CoutConvive(new MontantPrevu(somme.divide(BigDecimal.valueOf(nombre), MathContext.DECIMAL128), estPartiel),
                Collections.nCopies(nombre, part), Ponderation.PARTS_EGALES);
    }
}
