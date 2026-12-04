package ca.vinaitsolution.vinafoodservice.recette.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;

/** Un brouillon sans ingrédient ou sans étape ne s'active pas : 422. */
public class VersionIncomplete extends RegleMetierViolee {

    public static final String CODE = "recette.version.incomplete";

    public VersionIncomplete() {
        super(CODE);
    }
}
