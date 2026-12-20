package ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.MotifRetourId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

/** Constat d'un article livré, saisi sur la version lue de la réception (EF-39 à EF-41). */
public record ConstaterArticleCommande(Article article, Saisie saisie, VersionAgregat versionLue, Acteur auteur) {

    /** Tenant, commande et denrée constatée. */
    public record Article(LocataireId locataire, CommandeId commande, DenreeId denree) {
    }

    /**
     * Quantité livrée ; qualité (conforme, sinon motif et quantité retournée exigés) ; substitution ; date de péremption et numéro de
     * lot du fournisseur inscrits.
     */
    public record Saisie(Optional<BigDecimal> livree, Qualite qualite, Optional<SaisieSubstitution> substitution, Tracabilite tracabilite) {
    }

    /** Date de péremption et numéro de lot du fournisseur inscrits (VF-12, VF-55) ; chacun facultatif. */
    public record Tracabilite(Optional<LocalDate> peremption, Optional<String> lot) {

        public static final Tracabilite AUCUNE = new Tracabilite(Optional.empty(), Optional.empty());
    }

    /** Conforme, ou non conforme avec son motif et la quantité rendue au livreur. */
    public record Qualite(boolean estConforme, Optional<MotifRetourId> motif, Optional<BigDecimal> retournee) {
    }

    /** Produit livré à la place de l'article : description, prix par unité de commande s'il diffère, acceptation. */
    public record SaisieSubstitution(Optional<String> description, Optional<BigDecimal> prix, boolean estAcceptee) {
    }
}
