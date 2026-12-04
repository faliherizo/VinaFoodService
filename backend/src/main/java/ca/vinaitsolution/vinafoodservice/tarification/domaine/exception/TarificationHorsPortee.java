package ca.vinaitsolution.vinafoodservice.tarification.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.AccesInterdit;

/** La permission ne vaut pas sur tout le tenant (utilisateur d'un fournisseur, d'un prestataire, ou limité à certains sites : ADR 0107) : les prix et contrats lui sont fermés (échec fermé) : 403. */
public class TarificationHorsPortee extends AccesInterdit {

    public static final String CODE = "tarification.portee.refusee";

    public TarificationHorsPortee() {
        super(CODE);
    }
}
