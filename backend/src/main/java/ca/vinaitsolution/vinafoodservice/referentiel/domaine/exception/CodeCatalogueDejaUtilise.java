package ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Code de catalogue déjà pris dans le tenant, ou code de valeur déjà pris dans le catalogue. */
public class CodeCatalogueDejaUtilise extends ConflitMetier {

    public static final String CATALOGUE = "referentiel.catalogue.code-deja-utilise";
    public static final String VALEUR = "referentiel.valeur.code-deja-utilise";

    public CodeCatalogueDejaUtilise(String code) {
        super(code);
    }
}
