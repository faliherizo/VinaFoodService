package ca.vinaitsolution.vinafoodservice.finance.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Qui a envoyé un transfert ne l'approuve ni ne le refuse (séparation des tâches, ADR 0134) : 409. */
public class ApprobationParLAuteur extends ConflitMetier {

    public static final String CODE = "finance.transfert.approbation-par-l-auteur";

    public ApprobationParLAuteur() {
        super(CODE);
    }
}
