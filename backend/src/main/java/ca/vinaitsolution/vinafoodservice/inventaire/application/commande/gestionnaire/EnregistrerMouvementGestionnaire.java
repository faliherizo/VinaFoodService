package ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.EnregistrerMouvementCommande;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.DenreesInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.EnvironnementEcriture;
import ca.vinaitsolution.vinafoodservice.inventaire.application.validator.AjustementValidation;
import ca.vinaitsolution.vinafoodservice.inventaire.application.validator.QuantiteValidation;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.DenreeInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.BornesQuantite;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DemandeMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Ecriture;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.MouvementId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Position;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;
import java.util.Set;

/**
 * Point d'entrée des autres modules (VF-11, CA-4 ; ADR 0123) : leurs abonnés aux événements de réception (VF-10), de production et
 * de pertes (VF-13), de traiteur et de transferts (VF-23) y enregistrent leurs mouvements. Aucune route ne l'expose ; la portée de
 * l'utilisateur a été contrôlée par le module émetteur. Un événement rejoué (même origine, même denrée) n'écrit rien.
 */
public class EnregistrerMouvementGestionnaire {

    private final DenreesInventaire denrees;
    private final EnvironnementEcriture environnement;

    public EnregistrerMouvementGestionnaire(DenreesInventaire denrees, EnvironnementEcriture environnement) {
        this.denrees = denrees;
        this.environnement = environnement;
    }

    /**
     * @return le mouvement ajouté ; vide si cette origine l'a déjà écrit pour cette denrée
     * @throws ValidationEchouee sur {@code denreeId}, {@code quantite}, {@code uniteId} ou {@code coutUnitaire}
     */
    public Optional<MouvementId> traiter(EnregistrerMouvementCommande commande) {
        EnregistrerMouvementCommande.Mouvement mouvement = commande.mouvement();
        DemandeMouvement demande = demande(commande, mouvement);
        EnregistrerMouvementCommande.Provenance provenance = commande.provenance();
        Ecriture ecriture = new Ecriture(commande.locataire(), commande.site(), provenance.auteur(), provenance.survenuLe());
        return environnement.serialisation().sousVerrou(commande.locataire(), commande.site(), () -> {
            if (environnement.ecriture().existe(commande.locataire(), commande.site(), provenance.origine(), mouvement.denree())) {
                return Optional.empty();
            }
            return Optional.of(environnement.ecriture().ajouter(ecriture, demande).id());
        });
    }

    private DemandeMouvement demande(EnregistrerMouvementCommande commande, EnregistrerMouvementCommande.Mouvement mouvement) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<DenreeInventaireVue> denree = Optional.ofNullable(denrees.denrees(commande.locataire(), Set.of(mouvement.denree()))
                .get(mouvement.denree()));
        if (denree.isEmpty()) {
            erreurs.ajouter("denreeId", AjustementValidation.DENREE_INCONNUE);
        }
        Optional<BigDecimal> quantite = QuantiteValidation.enUnitePrincipale(denree, mouvement.quantite(), BornesQuantite::estAjustement,
                erreurs);
        erreurs.verifier();
        BigDecimal enUnitePrincipale = quantite.orElseThrow();
        Optional<BigDecimal> cout = mouvement.coutUnitaire().map(parUniteSaisie -> parUniteSaisie
                .multiply(mouvement.quantite().valeur().orElseThrow().abs())
                .divide(enUnitePrincipale.abs(), Position.DECIMALES_COUT, RoundingMode.HALF_UP));
        return new DemandeMouvement(mouvement.denree(), mouvement.nature(), enUnitePrincipale, denree.orElseThrow().conversions().unitePrincipale(),
                cout, DemandeMouvement.Justification.parOrigine(commande.provenance().origine()));
    }
}
