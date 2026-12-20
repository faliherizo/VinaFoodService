package ca.vinaitsolution.vinafoodservice.traiteur.api.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.traiteur.api.dto.ArticleTraiteurDemande;
import ca.vinaitsolution.vinafoodservice.traiteur.api.dto.BesoinTraiteurDemande;
import ca.vinaitsolution.vinafoodservice.traiteur.api.dto.ImputationTraiteurReponse;
import ca.vinaitsolution.vinafoodservice.traiteur.api.dto.CoutTraiteurReponse;
import ca.vinaitsolution.vinafoodservice.traiteur.api.dto.DemandeTraiteurDemande;
import ca.vinaitsolution.vinafoodservice.traiteur.api.dto.DemandeTraiteurDetailReponse;
import ca.vinaitsolution.vinafoodservice.traiteur.api.dto.DemandeTraiteurSiteReponse;
import ca.vinaitsolution.vinafoodservice.traiteur.api.dto.DenreeTraiteurReponse;
import ca.vinaitsolution.vinafoodservice.traiteur.api.dto.MaDemandeTraiteurReponse;
import ca.vinaitsolution.vinafoodservice.traiteur.api.dto.MetsTraiteurReponse;
import ca.vinaitsolution.vinafoodservice.traiteur.api.dto.ParametresTraiteurReponse;
import ca.vinaitsolution.vinafoodservice.traiteur.api.dto.ReferencesTraiteurReponse;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.ArticleSaisiCommande;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.AvisSaisiCommande;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.BesoinSaisiCommande;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.BesoinVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.CoutEstimeVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.DemandeDetailVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.CoutServiceVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.DemandeExamineeVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.ImputationTraiteurVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.DemandeResumeVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.DemandeSiteVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.DenreeTraiteurVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.MaDemandeVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.MetsTraiteurVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.ParametresTraiteurVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.ReferenceTraiteurVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.ReferencesTraiteurVue;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

/** Passage entre le contrat HTTP du service de traiteur et ses commandes, requêtes et vues. */
public final class TraiteurApiMappeur {

    private static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("HH:mm");

    private TraiteurApiMappeur() {
    }

    public static BesoinSaisiCommande besoin(DemandeTraiteurDemande demande) {
        return besoin(new BesoinTraiteurDemande(demande.typeTraiteurId(), demande.date(), demande.heure(), demande.personnes(),
                demande.lieu(), demande.restrictions(), demande.remarques(), demande.courrielAvis(), demande.consentementAvis()));
    }

    /** Adresse d'avis et consentement saisis ; un consentement absent vaut refus. */
    public static AvisSaisiCommande avis(BesoinTraiteurDemande demande) {
        return new AvisSaisiCommande(demande.courrielAvis(), Boolean.TRUE.equals(demande.consentementAvis()));
    }

    public static AvisSaisiCommande avis(DemandeTraiteurDemande demande) {
        return new AvisSaisiCommande(demande.courrielAvis(), Boolean.TRUE.equals(demande.consentementAvis()));
    }

    public static BesoinSaisiCommande besoin(BesoinTraiteurDemande demande) {
        return new BesoinSaisiCommande(Optional.ofNullable(demande.typeTraiteurId()), new BesoinSaisiCommande.Moment(
                Optional.ofNullable(demande.date()), Optional.ofNullable(demande.heure())), demande.personnes(),
                new BesoinSaisiCommande.Textes(demande.lieu(), demande.restrictions(), demande.remarques()));
    }

    public static List<ArticleSaisiCommande> articles(List<ArticleTraiteurDemande> articles) {
        return articles == null ? List.of() : articles.stream().filter(Objects::nonNull)
                .map(article -> new ArticleSaisiCommande(article.nature(), article.objetId(), article.quantite())).toList();
    }

    public static ReferencesTraiteurReponse references(ReferencesTraiteurVue vue) {
        return new ReferencesTraiteurReponse(vue.typesTraiteur().stream().map(TraiteurApiMappeur::reference).toList(),
                vue.unites().stream().map(TraiteurApiMappeur::reference).toList(),
                vue.sites().stream().map(site -> new ReferencesTraiteurReponse.SiteTraiteur(site.id(), site.nom())).toList(),
                vue.delaiMinimalHeures(), vue.avisCourrielResident(), vue.cataloguesManquants());
    }

    public static MaDemandeTraiteurReponse maDemande(MaDemandeVue vue) {
        DemandeResumeVue demande = vue.demande();
        BesoinVue besoin = demande.besoin();
        return new MaDemandeTraiteurReponse(demande.id(), demande.siteId(), vue.nomSite(), besoin.typeTraiteurId(), besoin.date(),
                heure(besoin.heure()), besoin.personnes(), besoin.lieu(), besoin.restrictions().orElse(null),
                besoin.remarques().orElse(null), demande.etat(), demande.message().orElse(null), demande.depot().le(),
                demande.courrielAvis().orElse(null));
    }

    public static DemandeTraiteurSiteReponse demandeSite(DemandeSiteVue vue) {
        DemandeResumeVue demande = vue.demande();
        BesoinVue besoin = demande.besoin();
        return new DemandeTraiteurSiteReponse(demande.id(), besoin.typeTraiteurId(), besoin.date(), heure(besoin.heure()),
                besoin.personnes(), vue.demandeur().orElse(null), demande.etat(), demande.depot().le(), demande.courrielAvis().isPresent());
    }

    public static DemandeTraiteurDetailReponse detail(DemandeExamineeVue vue) {
        DemandeDetailVue detail = vue.detail();
        DemandeResumeVue demande = detail.demande();
        BesoinVue besoin = demande.besoin();
        return new DemandeTraiteurDetailReponse(demande.id(), demande.siteId(), besoin.typeTraiteurId(), besoin.date(),
                heure(besoin.heure()), besoin.personnes(), besoin.lieu(), besoin.restrictions().orElse(null),
                besoin.remarques().orElse(null), demande.etat(), vue.demandeur().orElse(null), demande.depot().le(),
                demande.message().orElse(null), detail.proposition().stream().map(article ->
                new DemandeTraiteurDetailReponse.ArticleTraiteurPropose(article.nature(), article.objetId(), article.nom(),
                        article.quantite(), article.uniteId().orElse(null))).toList(),
                detail.cout().flatMap(cout -> cout.montant().map(montant ->
                        new DemandeTraiteurDetailReponse.CoutTraiteurEstime(montant, cout.estPartiel()))).orElse(null),
                detail.historique().stream().map(etape -> new DemandeTraiteurDetailReponse.EtapeTraiteur(etape.etat(), etape.le(),
                        etape.message().orElse(null))).toList(), demande.courrielAvis().isPresent(),
                vue.service().map(TraiteurApiMappeur::coutService).orElse(null));
    }

    private static DemandeTraiteurDetailReponse.CoutServiceTraiteur coutService(CoutServiceVue cout) {
        Optional<CoutServiceVue.Montants> montants = cout.montants();
        return new DemandeTraiteurDetailReponse.CoutServiceTraiteur(cout.reference(), cout.categorie(), cout.etabliLe(),
                montants.map(CoutServiceVue.Montants::valeurSorties).orElse(null),
                montants.map(CoutServiceVue.Montants::forfaitParPersonne).orElse(null),
                montants.map(CoutServiceVue.Montants::personnes).orElse(null), montants.map(CoutServiceVue.Montants::montant).orElse(null));
    }

    public static ImputationTraiteurReponse imputation(ImputationTraiteurVue vue) {
        return new ImputationTraiteurReponse(vue.categorie(), vue.forfaits().stream()
                .map(forfait -> new ImputationTraiteurReponse.Forfait(forfait.typeTraiteurId(), forfait.montantParPersonne())).toList(),
                vue.version());
    }

    public static CoutTraiteurReponse cout(CoutEstimeVue vue) {
        return new CoutTraiteurReponse(vue.montant().orElse(null), vue.estPartiel());
    }

    public static MetsTraiteurReponse mets(MetsTraiteurVue vue) {
        return new MetsTraiteurReponse(vue.id(), vue.nom());
    }

    public static DenreeTraiteurReponse denree(DenreeTraiteurVue vue) {
        return new DenreeTraiteurReponse(vue.id(), vue.nom(), vue.unitePrincipaleId());
    }

    public static ParametresTraiteurReponse parametres(ParametresTraiteurVue vue) {
        return new ParametresTraiteurReponse(vue.delaiMinimalHeures(), vue.avisCourrielResident(), vue.version());
    }

    public static Pagination pagination(Integer page, Integer taille) {
        return new Pagination(Objects.requireNonNullElse(page, 1), Objects.requireNonNullElse(taille, Pagination.TAILLE_PAR_DEFAUT));
    }

    public static <T, R> PageReponse<R> page(Page<T> page, Function<T, R> conversion) {
        return new PageReponse<>(page.elements().stream().map(conversion).toList(), page.page(), page.taille(), page.total(),
                page.totalPages());
    }

    private static ReferencesTraiteurReponse.ReferenceTraiteur reference(ReferenceTraiteurVue vue) {
        return new ReferencesTraiteurReponse.ReferenceTraiteur(vue.id(), vue.code(), vue.libelles(), vue.estEnVigueur());
    }

    private static String heure(LocalTime heure) {
        return HEURE.format(heure);
    }
}
