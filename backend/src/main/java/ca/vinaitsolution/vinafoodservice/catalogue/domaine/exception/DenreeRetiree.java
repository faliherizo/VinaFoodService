package ca.vinaitsolution.vinafoodservice.catalogue.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** La denrée est retirée du catalogue : elle reste lisible (les données passées la citent) mais ne se modifie plus : 409. */
public class DenreeRetiree extends ConflitMetier {

    public static final String CODE = "catalogue.denree.retiree";

    public DenreeRetiree() {
        super(CODE);
    }
}
