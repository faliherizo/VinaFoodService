package ca.vinaitsolution.vinafoodservice.audit.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;

/** Le contenu d'une commande de configuration dépasse la taille journalisable : la modification est refusée (MT-05, règle 2). */
public class ContenuTropVolumineux extends RegleMetierViolee {

    public static final String CODE = "audit.journal.contenu-trop-volumineux";

    public ContenuTropVolumineux() {
        super(CODE);
    }
}
