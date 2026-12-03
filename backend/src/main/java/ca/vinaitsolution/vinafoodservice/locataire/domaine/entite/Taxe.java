package ca.vinaitsolution.vinafoodservice.locataire.domaine.entite;

import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.CodeTaxe;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.DefinitionTaxe;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.TaxeAppliquee;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.TaxeId;

import java.util.Objects;

/** Taxe de la plateforme (MT-10 c, règle 2) : son code ne change pas ; libellé, taux, rang et état, si. */
public final class Taxe {

    private final TaxeId id;
    private final CodeTaxe code;
    private DefinitionTaxe definition;

    public Taxe(TaxeId id, CodeTaxe code, DefinitionTaxe definition) {
        this.id = Objects.requireNonNull(id, "id");
        this.code = Objects.requireNonNull(code, "code");
        this.definition = Objects.requireNonNull(definition, "definition");
    }

    public void modifier(DefinitionTaxe nouvelle) {
        definition = Objects.requireNonNull(nouvelle, "nouvelle");
    }

    public TaxeAppliquee appliquee() {
        return new TaxeAppliquee(code.valeur(), definition.libelle(), definition.taux());
    }

    public TaxeId id() {
        return id;
    }

    public CodeTaxe code() {
        return code;
    }

    public DefinitionTaxe definition() {
        return definition;
    }
}
