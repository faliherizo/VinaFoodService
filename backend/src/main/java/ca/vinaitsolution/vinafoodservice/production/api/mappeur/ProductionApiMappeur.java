package ca.vinaitsolution.vinafoodservice.production.api.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.production.api.dto.PertesDemande;
import ca.vinaitsolution.vinafoodservice.production.application.critere.CriteresPertes;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.production.api.dto.DenreeProductionReponse;
import ca.vinaitsolution.vinafoodservice.production.api.dto.JourneeProductionReponse;
import ca.vinaitsolution.vinafoodservice.production.api.dto.MetsProductionReponse;
import ca.vinaitsolution.vinafoodservice.production.api.dto.ParametresProductionReponse;
import ca.vinaitsolution.vinafoodservice.production.api.dto.PerteReponse;
import ca.vinaitsolution.vinafoodservice.production.api.dto.ReferencesProductionReponse;
import ca.vinaitsolution.vinafoodservice.production.api.dto.SurplusReponse;
import ca.vinaitsolution.vinafoodservice.production.application.vue.DenreeProductionVue;
import ca.vinaitsolution.vinafoodservice.production.application.vue.JourneeProductionVue;
import ca.vinaitsolution.vinafoodservice.production.application.vue.LieuProductionVue;
import ca.vinaitsolution.vinafoodservice.production.application.vue.MetsProductionVue;
import ca.vinaitsolution.vinafoodservice.production.application.vue.ParametresProductionVue;
import ca.vinaitsolution.vinafoodservice.production.application.vue.PerteVue;
import ca.vinaitsolution.vinafoodservice.production.application.vue.ProductionVue;
import ca.vinaitsolution.vinafoodservice.production.application.vue.ReferenceProductionVue;
import ca.vinaitsolution.vinafoodservice.production.application.vue.ReferencesProductionVue;
import ca.vinaitsolution.vinafoodservice.production.application.vue.SurplusVue;

import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/** Passage des vues du module production aux réponses de l'API ; une valeur absente devient {@code null}. */
public final class ProductionApiMappeur {

    private static final String PERIODE_INVALIDE = "production.periode-invalide";

    private ProductionApiMappeur() {
    }

    public static ReferencesProductionReponse references(ReferencesProductionVue vue) {
        return new ReferencesProductionReponse(references(vue.typesRepas()), references(vue.categoriesPerte()),
                references(vue.causesPerte()), references(vue.unites()), vue.lieux().stream().map(ProductionApiMappeur::lieu).toList(),
                vue.cataloguesManquants());
    }

    public static MetsProductionReponse mets(MetsProductionVue vue) {
        return new MetsProductionReponse(vue.id(), vue.nom());
    }

    public static DenreeProductionReponse denree(DenreeProductionVue vue) {
        return new DenreeProductionReponse(vue.id(), vue.nom(), vue.unitePrincipaleId());
    }

    public static JourneeProductionReponse journee(JourneeProductionVue vue) {
        return new JourneeProductionReponse(vue.siteId(), vue.jour(), vue.seuilEcartPourcentage(),
                vue.productions().stream().map(ProductionApiMappeur::production).toList());
    }

    public static SurplusReponse surplus(SurplusVue vue) {
        return new SurplusReponse(vue.id(), vue.repas().jour(), vue.repas().typeRepasId(), vue.mets().recetteId(), vue.mets().nom(),
                vue.mets().portions(), vue.conservation().utiliserAuPlusTard(), vue.conservation().lieuId(),
                vue.conservation().nomLieu(), vue.productionId().orElse(null), vue.reemploi(), vue.saisieLe());
    }

    public static PerteReponse perte(PerteVue vue) {
        PerteVue.Constat constat = vue.constat();
        PerteVue.Classement classement = vue.classement();
        return new PerteReponse(vue.id(), constat.jour(), constat.typeRepasId().orElse(null),
                new PerteReponse.ObjetPerteReponse(constat.objet().nature(), constat.objet().id(), constat.objet().nom()), constat.quantite(),
                constat.uniteId().orElse(null), classement.categorieId(), classement.causeId(), classement.lieuId().orElse(null),
                classement.commentaire().orElse(null), vue.evaluation().valeur().orElse(null), vue.evaluation().valeurPartielle(),
                vue.evaluation().depassementConfirme(),
                vue.correction().map(correction -> new PerteReponse.Correction(correction.perteId(), correction.motif())).orElse(null),
                vue.saisieLe());
    }

    public static ParametresProductionReponse parametres(ParametresProductionVue vue) {
        return new ParametresProductionReponse(vue.seuilEcartPourcentage(), vue.dureeConservationSurplusJours(), vue.version());
    }

    /** Filtres du registre des pertes : site, début et fin requis, nommés par champ s'ils manquent. */
    public static CriteresPertes criteres(PertesDemande demande) {
        ErreursValidation erreurs = new ErreursValidation();
        if (demande.siteId() == null) {
            erreurs.ajouter("siteId", "production.perte.site-inconnu");
        }
        if (demande.du() == null) {
            erreurs.ajouter("du", PERIODE_INVALIDE);
        }
        if (demande.au() == null) {
            erreurs.ajouter("au", PERIODE_INVALIDE);
        }
        erreurs.verifier();
        return new CriteresPertes(new SiteId(demande.siteId()), demande.du(), demande.au());
    }

    public static Pagination pagination(Integer page, Integer taille) {
        return new Pagination(Objects.requireNonNullElse(page, 1), Objects.requireNonNullElse(taille, Pagination.TAILLE_PAR_DEFAUT));
    }

    public static <T, R> PageReponse<R> page(Page<T> page, Function<T, R> conversion) {
        return new PageReponse<>(page.elements().stream().map(conversion).toList(), page.page(), page.taille(), page.total(),
                page.totalPages());
    }

    private static JourneeProductionReponse.Production production(ProductionVue vue) {
        ProductionVue.Quantites quantites = vue.quantites();
        return new JourneeProductionReponse.Production(vue.id(), vue.typeRepasId(), vue.recetteId(), vue.nomMets(),
                quantites.planifiee(), quantites.produite().orElse(null), quantites.servie().orElse(null),
                quantites.ecartPourcentage().orElse(null), vue.motifEcart().orElse(null), quantites.etat(), vue.saisiePar(),
                vue.saisieLe());
    }

    private static List<ReferencesProductionReponse.Reference> references(List<ReferenceProductionVue> valeurs) {
        return valeurs.stream().map(valeur -> new ReferencesProductionReponse.Reference(valeur.id(), valeur.code(), valeur.libelles(),
                valeur.estEnVigueur())).toList();
    }

    private static ReferencesProductionReponse.Lieu lieu(LieuProductionVue vue) {
        return new ReferencesProductionReponse.Lieu(vue.id(), vue.code(), vue.nom(), vue.typeId().orElse(null));
    }
}
