package ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.RemplacerParametresFinanceCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.service.PiecesComptables;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.VersionEnregistreeVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.ParametresFinance;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.ParametresFinanceRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Devise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SeuilApprobation;

import java.util.Optional;

/**
 * Remplace le seuil d'approbation des transferts et la devise de tenue du tenant sur la version lue (ADR 0040, ADR 0172) ; la devise
 * de tenue ne change plus dès que le tenant a un budget ou une écriture. Le remplacement est consigné au journal de configuration.
 */
public class RemplacerParametresFinanceGestionnaire {

    private final ParametresFinanceRepository parametres;
    private final PiecesComptables pieces;
    private final Horloge horloge;

    public RemplacerParametresFinanceGestionnaire(ParametresFinanceRepository parametres, PiecesComptables pieces, Horloge horloge) {
        this.parametres = parametres;
        this.pieces = pieces;
        this.horloge = horloge;
    }

    @ModificationConfiguration(domaine = "finance.parametres.remplacer")
    public VersionEnregistreeVue traiter(RemplacerParametresFinanceCommande commande) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<SeuilApprobation> seuil = erreurs.champ(() -> new SeuilApprobation(commande.reglages().seuilApprobation()));
        Optional<Optional<Devise>> devise = erreurs.champ(() -> commande.reglages().deviseTenue()
                .map(RemplacerParametresFinanceGestionnaire::deviseTenue));
        erreurs.verifier();
        ParametresFinance courants = parametres.charger(commande.locataire()).orElseGet(() -> ParametresFinance.parDefaut(commande.locataire()));
        Devise retenue = devise.orElseThrow().orElse(courants.deviseTenue());
        boolean aDesPieces = !retenue.equals(courants.deviseTenue()) && pieces.existent(commande.locataire());
        courants.remplacer(new ParametresFinance.Reglages(seuil.orElseThrow(), retenue), aDesPieces,
                new Modification(commande.versionLue(), commande.auteur(), horloge.maintenant()));
        parametres.enregistrer(courants, commande.versionLue());
        return new VersionEnregistreeVue(courants.revision().version().numero());
    }

    /** @throws ValidationEchouee sur {@code deviseTenue} si le code n'a pas la forme ISO 4217 */
    private static Devise deviseTenue(String code) {
        try {
            return new Devise(code);
        } catch (ValidationEchouee erreur) {
            throw ValidationEchouee.surLeChamp("deviseTenue", Devise.INVALIDE);
        }
    }
}
