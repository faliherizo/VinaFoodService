package ca.vinaitsolution.vinafoodservice.cout.api.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.api.dto.BornesReponse;
import ca.vinaitsolution.vinafoodservice.cout.api.dto.CoutRecetteReponse;
import ca.vinaitsolution.vinafoodservice.cout.api.dto.CoutsRecettesDemande;
import ca.vinaitsolution.vinafoodservice.cout.api.dto.FournisseurSiteReponse;
import ca.vinaitsolution.vinafoodservice.cout.api.dto.LigneCoutReponse;
import ca.vinaitsolution.vinafoodservice.cout.api.dto.OffreRetenueReponse;
import ca.vinaitsolution.vinafoodservice.cout.application.requete.CoutsRecettesRequete;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.BornesIntervalleVue;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.CoutRecetteVue;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.FournisseurSiteVue;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.LigneCoutVue;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.OffreRetenueVue;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.TypePlatId;

import java.util.Objects;
import java.util.Optional;

/** Vues du coût → réponses de l'API ; une valeur absente devient {@code null}. */
public final class CoutMappeur {

    public static final String SITE_REQUIS = "cout.site.requis";

    private CoutMappeur() {
    }

    /** @throws ValidationEchouee sur {@code siteId} s'il est absent */
    public static CoutsRecettesRequete requete(LocataireId locataire, CoutsRecettesDemande demande) {
        if (demande.siteId() == null) {
            throw ValidationEchouee.surLeChamp("siteId", SITE_REQUIS);
        }
        return new CoutsRecettesRequete(locataire, new SiteId(demande.siteId()), Optional.ofNullable(demande.date()),
                Optional.ofNullable(demande.typePlatId()).map(TypePlatId::new),
                new Pagination(Objects.requireNonNullElse(demande.page(), 1),
                        Objects.requireNonNullElse(demande.taille(), Pagination.TAILLE_PAR_DEFAUT)));
    }

    public static FournisseurSiteReponse fournisseur(FournisseurSiteVue fournisseur) {
        return new FournisseurSiteReponse(fournisseur.id(), fournisseur.nom().orElse(""));
    }

    public static BornesReponse bornes(BornesIntervalleVue bornes) {
        return new BornesReponse(bornes.typePlatId(), bornes.borneBasse(), bornes.borneHaute(), bornes.version());
    }

    public static PageReponse<CoutRecetteReponse> couts(Page<CoutRecetteVue> page) {
        return new PageReponse<>(page.elements().stream().map(CoutMappeur::cout).toList(), page.page(), page.taille(), page.total(),
                page.totalPages());
    }

    static CoutRecetteReponse cout(CoutRecetteVue cout) {
        CoutRecetteVue.Recette recette = cout.recette();
        return new CoutRecetteReponse(recette.id(), recette.nom(), recette.typePlatId(), recette.version(), recette.portionsBase(),
                cout.montants().cout(), cout.montants().coutParPortion(), cout.montants().estPartiel(),
                cout.intervalle().map(Enum::name).orElse(null), cout.lignes().stream().map(CoutMappeur::ligne).toList());
    }

    static LigneCoutReponse ligne(LigneCoutVue ligne) {
        LigneCoutVue.Denree denree = ligne.denree();
        return new LigneCoutReponse(ligne.rang(), denree.id(), denree.nom().orElse(null), denree.quantite().orElse(null),
                denree.unitePrincipaleId().orElse(null), ligne.cout().orElse(null), ligne.cause().map(Enum::name).orElse(null),
                ligne.offre().map(CoutMappeur::offre).orElse(null));
    }

    static OffreRetenueReponse offre(OffreRetenueVue offre) {
        return new OffreRetenueReponse(offre.fournisseurId(), offre.fournisseur().orElse(""), offre.articleId(), offre.codeProduit(), offre.format(),
                offre.prix(), offre.coutUnitaire());
    }
}
