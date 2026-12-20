package ca.vinaitsolution.vinafoodservice.approvisionnement.application.validator;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.ConstaterArticleCommande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.ReferencesApprovisionnement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.MotifRetourVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ConstatArticle;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.MotifRetourId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.NumeroLotFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.QuantiteRecue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Retour;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Substitution;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Optional;

/**
 * Saisie d'un constat → {@link ConstatArticle} (EF-39, EF-40) : chaque champ par son objet valeur, toutes les erreurs ensemble ; une
 * non-conformité exige un motif <strong>en vigueur</strong> du catalogue désigné et une quantité retournée ; puis les règles qui lient
 * les champs (retour au plus égal au livré, substitution refusée rendue en entier). Le numéro de lot du fournisseur, facultatif, garde
 * la forme de celui que l'avis de livraison annonce (VF-55).
 */
public class ConstatValidation {

    public static final String MOTIF_REQUIS = "approvisionnement.reception.motif-requis";
    public static final String MOTIF_INCONNU = "approvisionnement.reception.motif-inconnu";
    private static final String MOTIF = "motifRetourId";

    private final ReferencesApprovisionnement references;

    public ConstatValidation(ReferencesApprovisionnement references) {
        this.references = references;
    }

    /** @throws ValidationEchouee sur chaque champ refusé */
    public ConstatArticle valider(LocataireId locataire, ConstaterArticleCommande.Saisie saisie) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<QuantiteRecue> livree = erreurs.champ(() -> QuantiteRecue.livree(saisie.livree().orElse(null)));
        Optional<Retour> retour = saisie.qualite().estConforme() ? Optional.empty() : retour(locataire, saisie.qualite(), erreurs);
        Optional<Substitution> substitution = saisie.substitution().flatMap(produit -> erreurs.champ(() -> new Substitution(
                produit.description().orElse(null), produit.prix(), produit.estAcceptee())));
        Optional<NumeroLotFournisseur> lot = erreurs.champ(() -> NumeroLotFournisseur.saisi(saisie.tracabilite().lot()))
                .flatMap(inscrit -> inscrit);
        erreurs.verifier();
        return new ConstatArticle(livree.orElseThrow(), retour, substitution, saisie.tracabilite().peremption(), lot);
    }

    private Optional<Retour> retour(LocataireId locataire, ConstaterArticleCommande.Qualite qualite, ErreursValidation erreurs) {
        Optional<MotifRetourId> motif = qualite.motif();
        if (motif.isEmpty()) {
            erreurs.ajouter(MOTIF, MOTIF_REQUIS);
        } else if (!estEnVigueur(locataire, motif.get())) {
            erreurs.ajouter(MOTIF, MOTIF_INCONNU);
        }
        Optional<QuantiteRecue> quantite = erreurs.champ(() -> QuantiteRecue.retournee(qualite.retournee().orElse(null)));
        return motif.flatMap(choisi -> quantite.map(rendue -> new Retour(choisi, rendue)));
    }

    private boolean estEnVigueur(LocataireId locataire, MotifRetourId motif) {
        return references.motifsRetour(locataire).stream().filter(MotifRetourVue::estEnVigueur)
                .anyMatch(valeur -> valeur.id().equals(motif.valeur()));
    }
}
