package ca.vinaitsolution.vinafoodservice.locataire.application.validator;

import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.CreerOffreCommande.ContenuOffre;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.CreerOffreCommande;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.ModulesConnus;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.CodeModule;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.CodeOffre;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.CompositionOffre;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.DefinitionOffre;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.NomOffre;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.QuotaLicences;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/** Valide une offre saisie (MT-10 b, règle 2) : toutes les erreurs de la demande rapportées ensemble, chacune sur son champ. */
public class OffreValidator {

    private final ModulesConnus connus;

    public OffreValidator(ModulesConnus connus) {
        this.connus = connus;
    }

    public OffreValidee valider(CreerOffreCommande commande) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<CodeOffre> code = erreurs.champ(() -> new CodeOffre(commande.code()));
        Optional<DefinitionOffre> definition = definition(commande.contenu(), erreurs);
        erreurs.verifier();
        return new OffreValidee(code.orElseThrow(), definition.orElseThrow());
    }

    public DefinitionOffre valider(ContenuOffre contenu) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<DefinitionOffre> definition = definition(contenu, erreurs);
        erreurs.verifier();
        return definition.orElseThrow();
    }

    private Optional<DefinitionOffre> definition(ContenuOffre contenu, ErreursValidation erreurs) {
        Optional<NomOffre> nom = erreurs.champ(() -> new NomOffre(contenu.nom()));
        Optional<QuotaLicences> quota = erreurs.champ(() -> QuotaLicences.demande(contenu.licencesIncluses(), contenu.plafondLicences()));
        Optional<CompositionOffre> composition = erreurs.champ(() -> composition(contenu));
        return nom.flatMap(valide -> composition.flatMap(modules -> quota.map(licences -> new DefinitionOffre(valide, modules, licences))));
    }

    private CompositionOffre composition(ContenuOffre contenu) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<Set<CodeModule>> inclus = erreurs.champ(() -> codes(contenu.modulesInclus(), "modulesInclus"));
        Optional<Set<CodeModule>> optionnels = erreurs.champ(() -> codes(contenu.modulesOptionnels(), "modulesOptionnels"));
        erreurs.verifier();
        CompositionOffre composition = new CompositionOffre(inclus.orElseThrow(), optionnels.orElseThrow());
        connus.politique().verifierComposition(composition);
        return composition;
    }

    private static Set<CodeModule> codes(List<String> valeurs, String champ) {
        return valeurs.stream().map(valeur -> CodeModule.duChamp(valeur, champ))
                .collect(Collectors.toSet());
    }

    /** Offre valide, prête à ajouter au catalogue. */
    public record OffreValidee(CodeOffre code, DefinitionOffre definition) {
    }
}
