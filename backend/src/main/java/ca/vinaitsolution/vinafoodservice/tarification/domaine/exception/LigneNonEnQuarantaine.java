package ca.vinaitsolution.vinafoodservice.tarification.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** La ligne n'attend pas d'examen (déjà examinée, appliquée ou en erreur) : 409. */
public class LigneNonEnQuarantaine extends ConflitMetier {

    public static final String CODE = "tarification.ligne.non-en-quarantaine";

    public LigneNonEnQuarantaine() {
        super(CODE);
    }
}
