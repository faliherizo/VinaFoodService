package ca.vinaitsolution.vinafoodservice.tarification.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.PlafondPrixConvenusAtteint;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.PrixDejaConvenu;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ArticleRetenu;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ContratId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.Montant;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.NumeroContrat;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.PeriodeContrat;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.Tolerance;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Contrat d'approvisionnement (VF-03, EF-43) : un fournisseur, un numéro, une période, de 1 à {@value #SITES_MAXIMUM} sites desservis
 * et au plus {@value #PRIX_MAXIMUM} prix convenus, un par article, en ajout seul (avenant : VF-21). Immuable et versionné.
 */
public record Contrat(Entete entete, Set<SiteId> sites, List<PrixConvenu> prixConvenus, Revision revision) {

    public static final int SITES_MAXIMUM = 200;
    public static final int PRIX_MAXIMUM = 500;
    static final String SITES_REQUIS = "tarification.contrat.sites-requis";
    static final String TROP_DE_SITES = "tarification.contrat.trop-de-sites";

    /** Identité, tenant, fournisseur, numéro et période. */
    public record Entete(ContratId id, LocataireId locataire, FournisseurId fournisseur, Conditions conditions) {

        public Entete {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(locataire, "locataire");
            Objects.requireNonNull(fournisseur, "fournisseur");
            Objects.requireNonNull(conditions, "conditions");
        }
    }

    /** Numéro et période du contrat. */
    public record Conditions(NumeroContrat numero, PeriodeContrat periode) {

        public Conditions {
            Objects.requireNonNull(numero, "numero");
            Objects.requireNonNull(periode, "periode");
        }
    }

    /** Prix convenu d'un article du fournisseur, et la tolérance admise à la facturation. */
    public record PrixConvenu(ArticleRetenu article, Montant prix, Tolerance tolerance) {

        public PrixConvenu {
            Objects.requireNonNull(article, "article");
            Objects.requireNonNull(prix, "prix");
            Objects.requireNonNull(tolerance, "tolerance");
        }
    }

    public Contrat {
        Objects.requireNonNull(entete, "entete");
        sites = Set.copyOf(sites);
        prixConvenus = List.copyOf(prixConvenus);
        Objects.requireNonNull(revision, "revision");
    }

    /** @throws ValidationEchouee sur {@code siteIds} sans site ou au-delà de {@value #SITES_MAXIMUM} */
    public static Contrat creer(Entete entete, Set<SiteId> sites, Acteur auteur, Instant le) {
        if (sites.isEmpty()) {
            throw ValidationEchouee.surLeChamp("siteIds", SITES_REQUIS);
        }
        if (sites.size() > SITES_MAXIMUM) {
            throw ValidationEchouee.surLeChamp("siteIds", TROP_DE_SITES);
        }
        return new Contrat(entete, sites, List.of(), Revision.initiale(auteur, le));
    }

    /**
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente si la version lue est dépassée
     * @throws PrixDejaConvenu                                                                     si l'article a déjà son prix
     * @throws PlafondPrixConvenusAtteint                                                          au-delà de {@value #PRIX_MAXIMUM}
     */
    public Contrat convenir(PrixConvenu prix, Modification modification) {
        Revision suivante = revision.succeder(modification);
        if (prixConvenus.stream().anyMatch(convenu -> convenu.article().article().equals(prix.article().article()))) {
            throw new PrixDejaConvenu();
        }
        if (prixConvenus.size() >= PRIX_MAXIMUM) {
            throw new PlafondPrixConvenusAtteint();
        }
        return new Contrat(entete, sites, Stream.concat(prixConvenus.stream(), Stream.of(prix)).toList(), suivante);
    }
}
