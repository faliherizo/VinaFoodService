package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Chaque article commandé doit être constaté (livré, même à zéro) avant l'attestation : 409. */
public class ArticlesAConstater extends ConflitMetier {

    public static final String CODE = "approvisionnement.reception.articles-a-constater";

    public ArticlesAConstater() {
        super(CODE);
    }
}
