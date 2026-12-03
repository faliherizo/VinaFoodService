package ca.vinaitsolution.vinafoodservice.locataire.application.validator;

import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.DefinirTarifOffreCommande;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.CodeModule;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.Montant;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.TarifOffre;

import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/** Valide un tarif saisi (MT-10 c, règle 1) : montants positifs ou nuls au cent près, chacun sur son champ. */
public class TarifValidator {

    public TarifOffre valider(DefinirTarifOffreCommande commande) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<Montant> abonnement = erreurs.champ(() -> Montant.saisi(commande.abonnement(), "abonnement"));
        Optional<Montant> licence = erreurs.champ(() -> Montant.saisi(commande.licenceEnSus(), "licenceEnSus"));
        Optional<Map<CodeModule, Montant>> modules = erreurs.champ(() -> commande.modules().entrySet().stream().collect(Collectors.toMap(
                prix -> CodeModule.duChamp(prix.getKey(), "prixModules"), prix -> Montant.saisi(prix.getValue(), "prixModules"))));
        erreurs.verifier();
        return new TarifOffre(abonnement.orElseThrow(), licence.orElseThrow(), modules.orElseThrow());
    }
}
