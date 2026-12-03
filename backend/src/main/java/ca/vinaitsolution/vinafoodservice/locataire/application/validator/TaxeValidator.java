package ca.vinaitsolution.vinafoodservice.locataire.application.validator;

import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.CreerTaxeCommande.ContenuTaxe;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.CodeTaxe;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.DefinitionTaxe;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.Taux;

import java.math.BigDecimal;
import java.util.Optional;

/** Valide une taxe saisie (MT-10 c, règle 2) : toutes les erreurs rapportées ensemble, chacune sur son champ. */
public class TaxeValidator {

    /** Taux provisoire : le libellé et le rang sont vérifiés même quand le taux saisi est refusé. */
    private static final Taux TAUX_PROVISOIRE = new Taux(BigDecimal.ZERO);
    private static final int ORDRE_ABSENT = -1;

    public TaxeValidee valider(String code, ContenuTaxe contenu) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<CodeTaxe> valide = erreurs.champ(() -> new CodeTaxe(code));
        Optional<DefinitionTaxe> definition = definition(contenu, erreurs);
        erreurs.verifier();
        return new TaxeValidee(valide.orElseThrow(), definition.orElseThrow());
    }

    public DefinitionTaxe valider(ContenuTaxe contenu) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<DefinitionTaxe> definition = definition(contenu, erreurs);
        erreurs.verifier();
        return definition.orElseThrow();
    }

    private static Optional<DefinitionTaxe> definition(ContenuTaxe contenu, ErreursValidation erreurs) {
        Optional<Taux> taux = erreurs.champ(() -> Taux.saisi(contenu.taux()));
        int ordre = contenu.ordre() == null ? ORDRE_ABSENT : contenu.ordre();
        Optional<DefinitionTaxe> definition = erreurs.champ(() -> new DefinitionTaxe(contenu.libelle(), taux.orElse(TAUX_PROVISOIRE),
                ordre, Boolean.TRUE.equals(contenu.estActive())));
        return taux.flatMap(valide -> definition);
    }

    /** Taxe valide, prête à ajouter. */
    public record TaxeValidee(CodeTaxe code, DefinitionTaxe definition) {
    }
}
