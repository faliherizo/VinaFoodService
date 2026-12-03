package ca.vinaitsolution.vinafoodservice.locataire.application.commande;

import ca.vinaitsolution.vinafoodservice.locataire.application.commande.CreerTaxeCommande.ContenuTaxe;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.TaxeId;

/** Modification d'une taxe ; son code ne change pas. */
public record ModifierTaxeCommande(TaxeId taxe, ContenuTaxe contenu) {
}
