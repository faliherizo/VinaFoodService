package ca.vinaitsolution.vinafoodservice.production.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.CategoriePerteId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.CausePerteId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.Commentaire;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.LieuId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.Motif;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.ObjetPerte;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.PerteId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.Quantite;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.Saisie;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.TypeRepasId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.Valorisation;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/**
 * Écriture du registre des pertes (EF-46, EF-50) : ce qui est perdu, où et quand, sa catégorie et sa cause, sa valeur au moment de
 * l'écriture. Le registre est en ajout seul (architecture, « historique en ajout seul ») : une perte ne se modifie jamais, elle se
 * corrige par une nouvelle écriture motivée qui la remplace.
 */
public record Perte(PerteId id, LocataireId locataire, Constat constat, Classement classement, Evaluation evaluation,
                    Optional<Correction> correction, Saisie saisie) {

    static final String QUANTITE_INVALIDE = "production.perte.quantite-invalide";

    /** Où, quand, quoi et combien ; le repas est facultatif (une perte d'inventaire n'en a pas). */
    public record Constat(SiteId site, LocalDate jour, Optional<TypeRepasId> repas, ObjetPerte objet, Quantite quantite) {

        public Constat {
            Objects.requireNonNull(site, "site");
            Objects.requireNonNull(jour, "jour");
            Objects.requireNonNull(repas, "repas");
            Objects.requireNonNull(objet, "objet");
            Objects.requireNonNull(quantite, "quantite");
        }
    }

    /** Catégorie et cause (référentiels du tenant), lieu et commentaire facultatifs. */
    public record Classement(CategoriePerteId categorie, CausePerteId cause, Optional<LieuId> lieu,
                             Optional<Commentaire> commentaire) {

        public Classement {
            Objects.requireNonNull(categorie, "categorie");
            Objects.requireNonNull(cause, "cause");
            Objects.requireNonNull(lieu, "lieu");
            Objects.requireNonNull(commentaire, "commentaire");
        }
    }

    /** Valeur au moment de l'écriture, si elle se calcule ; dépassement de la production confirmé par la personne (EF-63). */
    public record Evaluation(Optional<Valorisation> valorisation, boolean depassementConfirme) {

        public Evaluation {
            Objects.requireNonNull(valorisation, "valorisation");
        }
    }

    /** La perte que cette écriture corrige, et pourquoi. */
    public record Correction(PerteId corrigee, Motif motif) {

        public Correction {
            Objects.requireNonNull(corrigee, "corrigee");
            Objects.requireNonNull(motif, "motif");
        }
    }

    /** Ce qu'une correction change : quantité (zéro annule la perte), catégorie et cause ; et son motif. */
    public record Rectification(Quantite quantite, CategoriePerteId categorie, CausePerteId cause, Motif motif) {

        public Rectification {
            Objects.requireNonNull(quantite, "quantite");
            Objects.requireNonNull(categorie, "categorie");
            Objects.requireNonNull(cause, "cause");
            Objects.requireNonNull(motif, "motif");
        }
    }

    public Perte {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(constat, "constat");
        Objects.requireNonNull(classement, "classement");
        Objects.requireNonNull(evaluation, "evaluation");
        Objects.requireNonNull(correction, "correction");
        Objects.requireNonNull(saisie, "saisie");
        if (correction.isEmpty() && constat.quantite().estNulle()) {
            throw ValidationEchouee.surLeChamp("quantite", QUANTITE_INVALIDE);
        }
    }

    /**
     * La nouvelle écriture qui corrige celle-ci : même site, jour, repas, objet, lieu et commentaire ; quantité, catégorie et
     * cause rectifiées.
     */
    public Perte corrigee(PerteId nouvelle, Rectification rectification, Evaluation evaluationCorrigee, Saisie par) {
        Constat rectifie = new Constat(constat.site(), constat.jour(), constat.repas(), constat.objet(), rectification.quantite());
        Classement reclasse = new Classement(rectification.categorie(), rectification.cause(), classement.lieu(),
                classement.commentaire());
        return new Perte(nouvelle, locataire, rectifie, reclasse, evaluationCorrigee,
                Optional.of(new Correction(id, rectification.motif())), par);
    }
}
