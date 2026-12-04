package ca.vinaitsolution.vinafoodservice.organisation.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Code de région, de site ou de partenaire déjà pris dans le tenant, ou code de lieu de stockage déjà pris dans le site. */
public class CodeDejaUtilise extends ConflitMetier {

    public static final String REGION = "organisation.region.code-deja-utilise";
    public static final String INSTALLATION = "organisation.installation.code-deja-utilise";
    public static final String LIEU_STOCKAGE = "organisation.lieu-stockage.code-deja-utilise";
    public static final String PARTENAIRE = "organisation.partenaire.code-deja-utilise";

    public CodeDejaUtilise(String code) {
        super(code);
    }
}
