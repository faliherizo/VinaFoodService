package ca.vinaitsolution.vinafoodservice.finance.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FournisseurId;

import java.util.Optional;

/** Couche anticorruption vers les organisations partenaires : le nom d'un fournisseur du tenant, retenu sur la facture à la saisie. */
public interface FournisseursFacturation {

    /** Vide si l'identifiant ne désigne aucun fournisseur du tenant. */
    Optional<String> nom(LocataireId locataire, FournisseurId fournisseur);
}
