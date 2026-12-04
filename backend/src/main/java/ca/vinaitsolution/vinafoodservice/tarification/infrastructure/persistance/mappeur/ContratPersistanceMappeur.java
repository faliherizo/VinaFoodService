package ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.entite.Contrat;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ArticleId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ArticleRetenu;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ContratId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.Montant;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.NumeroContrat;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.PeriodeContrat;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.Tolerance;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.jpa.ContratJpa;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.jpa.PrixConvenuJpa;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.jpa.SiteContratJpa;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/** Entités JPA ⇄ agrégat {@link Contrat}. */
public final class ContratPersistanceMappeur {

    private ContratPersistanceMappeur() {
    }

    public static ContratJpa enregistrement(Contrat contrat) {
        Contrat.Entete entete = contrat.entete();
        PeriodeContrat periode = entete.conditions().periode();
        return new ContratJpa(new ContratJpa.Cle(entete.locataire().valeur(), entete.id().valeur()),
                new ContratJpa.Conditions(entete.fournisseur().valeur(), entete.conditions().numero().valeur(), periode.debut(),
                        periode.fin()), suivi(contrat));
    }

    public static ContratJpa.Suivi suivi(Contrat contrat) {
        Revision revision = contrat.revision();
        return new ContratJpa.Suivi(revision.version().numero(), revision.auteur().map(Acteur::sujet).orElseThrow(), revision.le());
    }

    public static List<SiteContratJpa> sites(Contrat contrat) {
        return contrat.sites().stream().map(site -> new SiteContratJpa(new SiteContratJpa.Cle(contrat.entete().locataire().valeur(),
                contrat.entete().id().valeur(), site.valeur()))).toList();
    }

    /** Prix convenu de rang {@code rang} (à partir de 1). */
    public static PrixConvenuJpa prixConvenu(Contrat contrat, int rang) {
        Contrat.PrixConvenu prix = contrat.prixConvenus().get(rang - 1);
        ArticleRetenu article = prix.article();
        return new PrixConvenuJpa(new PrixConvenuJpa.Cle(contrat.entete().locataire().valeur(), contrat.entete().id().valeur(),
                article.article().valeur()), rang, new PrixConvenuJpa.Article(article.denree().valeur(), article.codeProduit(),
                article.designation(), article.format()),
                new PrixConvenuJpa.Conditions(prix.prix().valeur(), prix.tolerance().pourcentage()));
    }

    public static Contrat contrat(ContratJpa contrat, List<SiteContratJpa> sites, List<PrixConvenuJpa> prixConvenus) {
        ContratJpa.Conditions conditions = contrat.conditions();
        Contrat.Entete entete = new Contrat.Entete(new ContratId(contrat.id()), new LocataireId(contrat.locataireId()),
                new FournisseurId(conditions.fournisseurId()), new Contrat.Conditions(new NumeroContrat(conditions.numero()),
                new PeriodeContrat(conditions.debut(), conditions.fin())));
        ContratJpa.Suivi suivi = contrat.suivi();
        return new Contrat(entete, sites.stream().map(site -> new SiteId(site.siteId())).collect(Collectors.toSet()),
                prixConvenus.stream().map(ContratPersistanceMappeur::prixConvenu).toList(),
                new Revision(new VersionAgregat(suivi.version()), Optional.of(new Acteur(suivi.par())), suivi.le()));
    }

    static Contrat.PrixConvenu prixConvenu(PrixConvenuJpa prix) {
        PrixConvenuJpa.Article article = prix.article();
        return new Contrat.PrixConvenu(new ArticleRetenu(new ArticleId(prix.articleId()), new DenreeId(article.denreeId()),
                article.codeProduit(), article.designation(), article.format()), new Montant(prix.conditions().prix()),
                new Tolerance(prix.conditions().tolerance()));
    }
}
