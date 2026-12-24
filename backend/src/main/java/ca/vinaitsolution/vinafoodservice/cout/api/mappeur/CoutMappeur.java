package ca.vinaitsolution.vinafoodservice.cout.api.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.api.dto.BornesReponse;
import ca.vinaitsolution.vinafoodservice.cout.api.dto.CoutRecetteReponse;
import ca.vinaitsolution.vinafoodservice.cout.api.dto.CoutVarianteReponse;
import ca.vinaitsolution.vinafoodservice.cout.api.dto.CoutVersionDemande;
import ca.vinaitsolution.vinafoodservice.cout.api.dto.CoutsRecettesDemande;
import ca.vinaitsolution.vinafoodservice.cout.api.dto.CoutsSelectionDemande;
import ca.vinaitsolution.vinafoodservice.cout.api.dto.FournisseurSiteReponse;
import ca.vinaitsolution.vinafoodservice.cout.api.dto.LigneCoutReponse;
import ca.vinaitsolution.vinafoodservice.cout.api.dto.OffreRetenueReponse;
import ca.vinaitsolution.vinafoodservice.cout.application.port.CompositionsCout;
import ca.vinaitsolution.vinafoodservice.cout.application.requete.CoutVarianteRequete;
import ca.vinaitsolution.vinafoodservice.cout.application.requete.CoutsRecettesRequete;
import ca.vinaitsolution.vinafoodservice.cout.application.requete.CoutsSelectionRequete;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.BornesDuTenantVue;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.BornesIntervalleVue;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.CoutLotVue;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.CoutRecetteVue;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.FournisseurSiteVue;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.LigneCoutVue;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.OffreRetenueVue;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.TypePlatId;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** Vues du coût → réponses de l'API ; une valeur absente devient {@code null}. */
public final class CoutMappeur {

    public static final String SITE_REQUIS = "cout.site.requis";
    public static final String SUBSTITUTION_INVALIDE = "cout.substitution.invalide";
    /** Une version compte au plus 60 ingrédients (recette, {@code ContenuVersion.INGREDIENTS_MAX}) : un choix par rang au plus. */
    private static final int CHOIX_MAX = 60;
    private static final Pattern SUBSTITUTION = Pattern.compile(
            "([1-9][0-9]?):([0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12})");

    private CoutMappeur() {
    }

    /** @throws ValidationEchouee sur {@code siteId} s'il est absent */
    public static CoutsRecettesRequete requete(LocataireId locataire, CoutsRecettesDemande demande) {
        return new CoutsRecettesRequete(locataire, site(demande.siteId()), Optional.ofNullable(demande.date()),
                Optional.ofNullable(demande.typePlatId()).map(TypePlatId::new),
                new Pagination(Objects.requireNonNullElse(demande.page(), 1),
                        Objects.requireNonNullElse(demande.taille(), Pagination.TAILLE_PAR_DEFAUT)));
    }

    /** @throws ValidationEchouee sur {@code siteId} s'il est absent */
    public static SiteId site(UUID siteId) {
        if (siteId == null) {
            throw ValidationEchouee.surLeChamp("siteId", SITE_REQUIS);
        }
        return new SiteId(siteId);
    }

    /**
     * Recettes d'une page du bottin à chiffrer ; un identifiant vide ({@code recetteId=}) est écarté, comme dans la saisie d'une
     * recette.
     *
     * @throws ValidationEchouee sur {@code siteId} s'il est absent
     */
    public static CoutsSelectionRequete selection(LocataireId locataire, CoutsSelectionDemande demande) {
        Set<UUID> recettes = Objects.requireNonNullElse(demande.recetteId(), List.<UUID>of()).stream().filter(Objects::nonNull)
                .collect(Collectors.toSet());
        return new CoutsSelectionRequete(locataire, site(demande.siteId()), Optional.ofNullable(demande.date()), recettes);
    }

    /**
     * Version demandée, ses composantes choisies et les portions de son lot.
     *
     * @throws ValidationEchouee sur {@code siteId} ou {@code substitution}
     */
    public static CoutVarianteRequete variante(LocataireId locataire, UUID recetteId, int numero, CoutVersionDemande demande) {
        CompositionsCout.Variante choisie = new CompositionsCout.Variante(recetteId, numero, substitutions(demande.substitution()));
        return new CoutVarianteRequete(locataire, site(demande.siteId()), Optional.ofNullable(demande.date()), choisie,
                Optional.ofNullable(demande.portions()));
    }

    /**
     * Composantes choisies d'une variante, comme pour la fiche et la valeur nutritive du bottin (EF-02) : {@code rang:denreeId},
     * répétable, au plus 60 ; aucune : la composition prévue.
     *
     * @throws ValidationEchouee sur {@code substitution} si une valeur est mal formée, un rang répété ou les choix trop nombreux
     */
    public static Map<Integer, UUID> substitutions(List<String> saisies) {
        List<String> recues = saisies == null ? List.of() : saisies;
        if (recues.size() > CHOIX_MAX) {
            throw ValidationEchouee.surLeChamp("substitution", SUBSTITUTION_INVALIDE);
        }
        Map<Integer, UUID> parRang = new HashMap<>();
        for (String saisie : recues) {
            Matcher lu = SUBSTITUTION.matcher(Objects.requireNonNullElse(saisie, ""));
            if (!lu.matches() || parRang.put(Integer.valueOf(lu.group(1)), UUID.fromString(lu.group(2))) != null) {
                throw ValidationEchouee.surLeChamp("substitution", SUBSTITUTION_INVALIDE);
            }
        }
        return parRang;
    }

    public static CoutVarianteReponse variante(CoutLotVue lot) {
        return new CoutVarianteReponse(cout(lot.cout()), new CoutVarianteReponse.LotCout(lot.portions(), lot.coutLot()));
    }

    public static FournisseurSiteReponse fournisseur(FournisseurSiteVue fournisseur) {
        return new FournisseurSiteReponse(fournisseur.id(), fournisseur.nom().orElse(""));
    }

    public static List<BornesReponse> bornes(BornesDuTenantVue bornes) {
        return bornes.bornes().stream().map(lues -> bornes(lues, bornes.devise())).toList();
    }

    static BornesReponse bornes(BornesIntervalleVue bornes, String devise) {
        return new BornesReponse(bornes.typePlatId(), bornes.borneBasse(), bornes.borneHaute(), devise, bornes.version());
    }

    public static PageReponse<CoutRecetteReponse> couts(Page<CoutRecetteVue> page) {
        return new PageReponse<>(page.elements().stream().map(CoutMappeur::cout).toList(), page.page(), page.taille(), page.total(),
                page.totalPages());
    }

    public static CoutRecetteReponse cout(CoutRecetteVue cout) {
        CoutRecetteVue.Recette recette = cout.recette();
        return new CoutRecetteReponse(recette.id(), recette.nom(), recette.typePlatId(), recette.version(), recette.portionsBase(),
                cout.montants().cout(), cout.montants().coutParPortion(), cout.montants().estPartiel(), cout.montants().devise(),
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
