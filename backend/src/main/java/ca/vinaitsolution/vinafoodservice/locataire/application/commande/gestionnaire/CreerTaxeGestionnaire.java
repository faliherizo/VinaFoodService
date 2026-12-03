package ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.CreerTaxeCommande;
import ca.vinaitsolution.vinafoodservice.locataire.application.validator.TaxeValidator;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.Taxe;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.TaxeRepository;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.TaxeId;

/** Ajoute une taxe de la plateforme (MT-10 c, règle 2) ; l'unicité du code est garantie par la base. */
public class CreerTaxeGestionnaire {

    private final TaxeValidator validator;
    private final TaxeRepository taxes;
    private final GenerateurIdentifiant generateur;

    public CreerTaxeGestionnaire(TaxeValidator validator, TaxeRepository taxes, GenerateurIdentifiant generateur) {
        this.validator = validator;
        this.taxes = taxes;
        this.generateur = generateur;
    }

    public TaxeId traiter(CreerTaxeCommande commande) {
        TaxeValidator.TaxeValidee validee = validator.valider(commande.code(), commande.contenu());
        Taxe taxe = new Taxe(new TaxeId(generateur.nouveau()), validee.code(), validee.definition());
        taxes.ajouter(taxe);
        return taxe.id();
    }
}
