package ca.vinaitsolution.vinafoodservice.catalogue.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.AccesInterdit;

/**
 * La permission de l'utilisateur ne vaut sur aucun site (utilisateur d'un fournisseur, prestataire sans affectation en cours,
 * organisation disparue : ADR 0107) : le catalogue du tenant lui est fermé (échec fermé) : 403.
 */
public class CatalogueHorsPortee extends AccesInterdit {

    public static final String CODE = "catalogue.portee.refusee";

    public CatalogueHorsPortee() {
        super(CODE);
    }
}
