package ca.vinaitsolution.vinafoodservice.locataire.application.commande;

import java.math.BigDecimal;

/** Ajout d'une taxe de la plateforme (MT-10 c, règle 2). */
public record CreerTaxeCommande(String code, ContenuTaxe contenu) {

    /** Contenu modifiable d'une taxe, tel que saisi : libellé, taux en pour cent, rang d'application, état. */
    public record ContenuTaxe(String libelle, BigDecimal taux, Integer ordre, Boolean estActive) {
    }
}
