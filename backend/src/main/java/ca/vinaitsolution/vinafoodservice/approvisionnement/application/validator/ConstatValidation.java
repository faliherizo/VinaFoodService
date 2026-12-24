package ca.vinaitsolution.vinafoodservice.approvisionnement.application.validator;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.ConstaterArticleCommande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.DenreesApprovisionnement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.LieuxApprovisionnement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.OffresFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.ReferencesApprovisionnement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.MotifRetourVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.Reception;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ArticleId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ConstatArticle;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ConversionsDenree;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.LieuStockageId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.MotifRetourId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.NumeroLotFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.OffreFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ProduitSubstitue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.QuantiteRecue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Retour;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Substitution;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Saisie d'un constat → {@link ConstatArticle} (EF-39 à EF-41) : chaque champ par son objet valeur, toutes les erreurs ensemble ; une
 * non-conformité exige un motif <strong>en vigueur</strong> du catalogue désigné et une quantité retournée ; puis les règles qui lient
 * les champs (retour au plus égal au livré, substitution refusée rendue en entier, lieu qui range un lot). Le numéro de lot du
 * fournisseur, facultatif, garde la forme de celui que l'avis de livraison annonce (VF-55). Le lieu de stockage doit être un lieu du
 * site de la réception ; le produit d'une autre denrée, une offre en vigueur du fournisseur de la commande au jour de la livraison,
 * figée au constat avec le nom et l'unité principale de sa denrée (VF-91).
 */
public class ConstatValidation {

    public static final String MOTIF_REQUIS = "approvisionnement.reception.motif-requis";
    public static final String MOTIF_INCONNU = "approvisionnement.reception.motif-inconnu";
    public static final String LIEU_INCONNU = "approvisionnement.reception.lieu-inconnu";
    public static final String SUBSTITUT_INCOMPLET = "approvisionnement.reception.substitut-incomplet";
    public static final String SUBSTITUT_INCONNU = "approvisionnement.reception.substitut-inconnu";
    private static final String MOTIF = "motifRetourId";
    private static final String ARTICLE_SUBSTITUT = "substitution.articleId";

    private final ReferencesApprovisionnement references;
    private final Catalogues catalogues;

    /** Lieux du site, offres du fournisseur et denrées du catalogue, lus pour le seul constat qui les nomme (VF-91). */
    public record Catalogues(LieuxApprovisionnement lieux, OffresFournisseur offres, DenreesApprovisionnement denrees) {
    }

    public ConstatValidation(ReferencesApprovisionnement references, Catalogues catalogues) {
        this.references = references;
        this.catalogues = catalogues;
    }

    /** @throws ValidationEchouee sur chaque champ refusé */
    public ConstatArticle valider(Reception reception, ConstaterArticleCommande.Saisie saisie) {
        LocataireId locataire = reception.locataire();
        ErreursValidation erreurs = new ErreursValidation();
        Optional<QuantiteRecue> livree = erreurs.champ(() -> QuantiteRecue.livree(saisie.livree().orElse(null)));
        Optional<Retour> retour = saisie.qualite().estConforme() ? Optional.empty() : retour(locataire, saisie.qualite(), erreurs);
        Optional<Substitution> substitution = saisie.substitution().flatMap(produit -> substitution(reception, produit, erreurs));
        Optional<NumeroLotFournisseur> lot = erreurs.champ(() -> NumeroLotFournisseur.saisi(saisie.tracabilite().lot()))
                .flatMap(inscrit -> inscrit);
        Optional<LieuStockageId> lieu = saisie.tracabilite().lieu();
        if (lieu.filter(choisi -> !estLieuDuSite(reception, choisi)).isPresent()) {
            erreurs.ajouter(ConstatArticle.CHAMP_LIEU, LIEU_INCONNU);
        }
        erreurs.verifier();
        return new ConstatArticle(livree.orElseThrow(), retour, substitution, saisie.tracabilite().peremption(), lot, lieu);
    }

    private Optional<Substitution> substitution(Reception reception, ConstaterArticleCommande.SaisieSubstitution saisie,
                                                ErreursValidation erreurs) {
        if (saisie.denree().isPresent() != saisie.article().isPresent()) {
            erreurs.ajouter(ARTICLE_SUBSTITUT, SUBSTITUT_INCOMPLET);
            return Optional.empty();
        }
        Optional<ProduitSubstitue> produit = saisie.denree().flatMap(denree -> produit(reception, denree, saisie.article().orElseThrow()));
        if (saisie.denree().isPresent() && produit.isEmpty()) {
            erreurs.ajouter(ARTICLE_SUBSTITUT, SUBSTITUT_INCONNU);
            return Optional.empty();
        }
        return erreurs.champ(() -> new Substitution(saisie.description().orElse(null), saisie.prix(), saisie.estAcceptee(), produit));
    }

    private Optional<ProduitSubstitue> produit(Reception reception, DenreeId denree, ArticleId article) {
        Reception.Origine origine = reception.entete().origine();
        List<OffreFournisseur> offres = catalogues.offres().offres(reception.locataire(), origine.fournisseur(), Set.of(denree),
                reception.entete().bon().livreLe()).getOrDefault(denree, List.of());
        Optional<OffreFournisseur> offre = offres.stream().filter(trouvee -> trouvee.article().equals(article)).findFirst();
        Optional<ConversionsDenree> nommee = offre.flatMap(trouvee -> Optional.ofNullable(catalogues.denrees()
                .denrees(reception.locataire(), Set.of(denree)).get(denree)));
        return nommee.map(conversions -> ProduitSubstitue.de(offre.orElseThrow(), conversions.nom(), conversions.unitePrincipale()));
    }

    private boolean estLieuDuSite(Reception reception, LieuStockageId lieu) {
        return catalogues.lieux().lieux(reception.locataire(), reception.entete().origine().site()).stream()
                .anyMatch(trouve -> trouve.id().equals(lieu.valeur()));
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
