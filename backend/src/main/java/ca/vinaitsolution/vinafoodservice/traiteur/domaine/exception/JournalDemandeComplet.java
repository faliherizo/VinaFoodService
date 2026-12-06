package ca.vinaitsolution.vinafoodservice.traiteur.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;

/** Le journal de la demande a atteint son nombre maximal d'étapes (allers-retours) : déposer une nouvelle demande, 422. */
public class JournalDemandeComplet extends RegleMetierViolee {

    public static final String CODE = "traiteur.demande.journal-complet";

    public JournalDemandeComplet() {
        super(CODE);
    }
}
