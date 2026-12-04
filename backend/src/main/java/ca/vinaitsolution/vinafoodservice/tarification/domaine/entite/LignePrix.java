package ca.vinaitsolution.vinafoodservice.tarification.domaine.entite;

import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.LigneNonEnQuarantaine;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ArticleRetenu;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ErreurLigne;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.Examen;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.Montant;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.SeuilVariation;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.StatutLigne;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.Variation;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Ligne d'une liste de prix (VF-03) : son numéro dans le fichier, ce qui a été saisi, le contrôle d'une ligne reconnue (article,
 * prix, ancien prix, variation), son statut, ses erreurs et son examen. Immuable : l'examen rend la ligne suivante.
 */
public record LignePrix(int numero, Saisie saisie, Optional<Controle> controle, StatutLigne statut, List<ErreurLigne> erreurs,
                        Optional<Examen> examen) {

    /** Longueur conservée d'une valeur saisie : le rapport cite la valeur sans stocker un contenu arbitraire. */
    public static final int LONGUEUR_CONSERVEE = 40;

    /** Code produit et prix tels qu'écrits dans le fichier, tronqués à {@value #LONGUEUR_CONSERVEE} caractères. */
    public record Saisie(String codeProduit, String prix) {

        public Saisie {
            codeProduit = tronquer(codeProduit);
            prix = tronquer(prix);
        }

        private static String tronquer(String valeur) {
            String texte = Objects.requireNonNullElse(valeur, "");
            return texte.length() > LONGUEUR_CONSERVEE ? texte.substring(0, LONGUEUR_CONSERVEE) : texte;
        }
    }

    /** Ligne reconnue : l'article, le nouveau prix, le prix en vigueur à la date de la liste et la variation entre les deux. */
    public record Controle(ArticleRetenu article, Montant prix, Optional<Montant> ancien, Optional<Variation> variation) {

        public Controle {
            Objects.requireNonNull(article, "article");
            Objects.requireNonNull(prix, "prix");
            Objects.requireNonNull(ancien, "ancien");
            Objects.requireNonNull(variation, "variation");
        }
    }

    public LignePrix {
        Objects.requireNonNull(saisie, "saisie");
        Objects.requireNonNull(controle, "controle");
        Objects.requireNonNull(statut, "statut");
        erreurs = List.copyOf(erreurs);
        Objects.requireNonNull(examen, "examen");
    }

    /** Ligne illisible ou non reconnue : ses erreurs, aucun prix. */
    public static LignePrix erronee(int numero, Saisie saisie, List<ErreurLigne> erreurs) {
        return new LignePrix(numero, saisie, Optional.empty(), StatutLigne.EN_ERREUR, erreurs, Optional.empty());
    }

    /**
     * Ligne reconnue, contrôlée contre le prix en vigueur : en quarantaine si la variation dépasse le seuil, appliquée sinon (ou
     * sans prix antérieur).
     */
    public static LignePrix controlee(int numero, Saisie saisie, Controle sansVariation, SeuilVariation seuil) {
        Optional<Variation> variation = sansVariation.ancien().map(ancien -> Variation.entre(ancien, sansVariation.prix()));
        StatutLigne statut = variation.filter(v -> v.depasse(seuil)).isPresent() ? StatutLigne.EN_QUARANTAINE : StatutLigne.APPLIQUEE;
        return new LignePrix(numero, saisie, Optional.of(new Controle(sansVariation.article(), sansVariation.prix(),
                sansVariation.ancien(), variation)), statut, List.of(), Optional.empty());
    }

    /** @throws LigneNonEnQuarantaine si la ligne n'attend pas d'examen */
    public LignePrix examiner(Examen examen) {
        if (statut != StatutLigne.EN_QUARANTAINE) {
            throw new LigneNonEnQuarantaine();
        }
        StatutLigne decision = examen.motif().isPresent() ? StatutLigne.REJETEE : StatutLigne.ACCEPTEE;
        return new LignePrix(numero, saisie, controle, decision, erreurs, Optional.of(examen));
    }
}
