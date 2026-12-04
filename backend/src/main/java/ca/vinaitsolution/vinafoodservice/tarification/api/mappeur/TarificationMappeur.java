package ca.vinaitsolution.vinafoodservice.tarification.api.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.tarification.api.dto.ContratReponse;
import ca.vinaitsolution.vinafoodservice.tarification.api.dto.ErreurLigneReponse;
import ca.vinaitsolution.vinafoodservice.tarification.api.dto.LignePrixReponse;
import ca.vinaitsolution.vinafoodservice.tarification.api.dto.ListePrixChargeeReponse;
import ca.vinaitsolution.vinafoodservice.tarification.api.dto.ListePrixReponse;
import ca.vinaitsolution.vinafoodservice.tarification.api.dto.OrganisationReferenceReponse;
import ca.vinaitsolution.vinafoodservice.tarification.api.dto.ParametresTarificationReponse;
import ca.vinaitsolution.vinafoodservice.tarification.api.dto.PrixConvenuReponse;
import ca.vinaitsolution.vinafoodservice.tarification.api.dto.ReferencesTarificationReponse;
import ca.vinaitsolution.vinafoodservice.tarification.api.dto.ResumeQuarantaineReponse;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ArticleLigneVue;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ContratDetailVue;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ContratVue;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.LignePrixVue;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ListePrixChargeeVue;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ListePrixVue;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ParametresTarificationVue;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.PrixConvenuVue;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ReferenceVue;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ReferencesTarificationVue;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ResumeQuarantaineVue;

import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/** Vues de la tarification ⇒ réponses de l'API ; une valeur absente devient {@code null}. */
public final class TarificationMappeur {

    private TarificationMappeur() {
    }

    public static Pagination pagination(Integer page, Integer taille) {
        return new Pagination(Objects.requireNonNullElse(page, 1), Objects.requireNonNullElse(taille, Pagination.TAILLE_PAR_DEFAUT));
    }

    public static <V, R> PageReponse<R> page(Page<V> page, Function<V, R> conversion) {
        return new PageReponse<>(page.elements().stream().map(conversion).toList(), page.page(), page.taille(), page.total(),
                page.totalPages());
    }

    public static ReferencesTarificationReponse references(ReferencesTarificationVue references) {
        return new ReferencesTarificationReponse(references.fournisseurs().stream().map(TarificationMappeur::reference).toList(),
                references.sites().stream().map(TarificationMappeur::reference).toList(), references.perimetre());
    }

    private static OrganisationReferenceReponse reference(ReferenceVue reference) {
        return new OrganisationReferenceReponse(reference.id(), reference.code(), reference.nom());
    }

    public static ParametresTarificationReponse parametres(ParametresTarificationVue parametres) {
        return new ParametresTarificationReponse(parametres.seuilVariation(), parametres.version());
    }

    public static ResumeQuarantaineReponse resume(ResumeQuarantaineVue resume) {
        return new ResumeQuarantaineReponse(resume.lignesEnQuarantaine(), resume.listesEnExamen(), resume.listesRejetees());
    }

    public static ListePrixChargeeReponse chargee(ListePrixChargeeVue liste) {
        return new ListePrixChargeeReponse(liste.id(), liste.etat(), liste.nombreLignes(), liste.enQuarantaine(), liste.enErreur());
    }

    public static ListePrixReponse liste(ListePrixVue liste) {
        return new ListePrixReponse(liste.id(), liste.fournisseurId(), liste.enVigueurLe(), liste.finVigueur().orElse(null),
                liste.source(), liste.etat(), liste.nombreLignes(), liste.enQuarantaine(), liste.enErreur(), liste.chargeeLe(),
                liste.version());
    }

    public static LignePrixReponse ligne(LignePrixVue ligne) {
        ArticleLigneVue article = ligne.article().orElse(null);
        return new LignePrixReponse(ligne.numero(), ligne.codeProduit(), ligne.prixSaisi(),
                article == null ? null : article.articleId(), article == null ? null : article.denreeId(),
                article == null ? null : article.designation(), article == null ? null : article.format(),
                ligne.ancienPrix().orElse(null), ligne.prix().orElse(null), ligne.variation().orElse(null), ligne.statut(),
                ligne.erreurs().stream().map(erreur -> new ErreurLigneReponse(erreur.colonne().orElse(null), erreur.code())).toList(),
                ligne.motif().orElse(null));
    }

    public static ContratReponse contrat(ContratVue contrat) {
        return contrat(contrat, null);
    }

    public static ContratReponse contrat(ContratDetailVue detail) {
        return contrat(detail.contrat(), detail.prixConvenus().stream().map(TarificationMappeur::prixConvenu).toList());
    }

    private static ContratReponse contrat(ContratVue contrat, List<PrixConvenuReponse> prixConvenus) {
        return new ContratReponse(contrat.id(), contrat.fournisseurId(), contrat.numero(), contrat.debut(), contrat.fin(),
                contrat.siteIds(), contrat.nombrePrixConvenus(), contrat.etat(), contrat.version(), prixConvenus);
    }

    private static PrixConvenuReponse prixConvenu(PrixConvenuVue prix) {
        return new PrixConvenuReponse(prix.articleId(), prix.codeProduit(), prix.designation(), prix.format(), prix.prix(),
                prix.tolerance());
    }
}
