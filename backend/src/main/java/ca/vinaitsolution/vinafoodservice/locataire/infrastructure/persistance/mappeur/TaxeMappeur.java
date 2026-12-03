package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinafoodservice.locataire.application.vue.TaxeVue;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.Taxe;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.CodeTaxe;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.DefinitionTaxe;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.Taux;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.TaxeId;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.jpa.TaxeJpa;

/** Taxe ↔ enregistrement JPA ↔ vue. */
public final class TaxeMappeur {

    private TaxeMappeur() {
    }

    public static TaxeJpa enregistrement(Taxe taxe) {
        DefinitionTaxe definition = taxe.definition();
        return new TaxeJpa(taxe.id().valeur(), taxe.code().valeur(), new TaxeJpa.Contenu(definition.libelle(),
                definition.taux().pourcentage(), definition.ordre(), definition.estActive()));
    }

    public static Taxe taxe(TaxeJpa jpa) {
        TaxeJpa.Contenu contenu = jpa.contenu();
        return new Taxe(new TaxeId(jpa.taxeId()), new CodeTaxe(jpa.code()), new DefinitionTaxe(contenu.libelle(),
                new Taux(contenu.taux()), contenu.ordre(), contenu.estActive()));
    }

    public static TaxeVue vue(TaxeJpa jpa) {
        TaxeJpa.Contenu contenu = jpa.contenu();
        return new TaxeVue(jpa.taxeId(), jpa.code(), contenu.libelle(), new Taux(contenu.taux()).pourcentage(), contenu.ordre(),
                contenu.estActive());
    }
}
