package ca.vinaitsolution.vinafoodservice.finance.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;

/** La semaine filtrée compte plus de factures que le contrôle n'en calcule d'un trait : 422 ; filtrer par fournisseur ou par site. */
public class ControleTropVaste extends RegleMetierViolee {

    public static final String CODE = "finance.controle.trop-de-factures";

    public ControleTropVaste() {
        super(CODE);
    }
}
