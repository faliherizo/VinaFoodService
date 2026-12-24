package ca.vinaitsolution.vinafoodservice.cout.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.port.BornesLecture;
import ca.vinaitsolution.vinafoodservice.cout.application.port.CompositionsCout;
import ca.vinaitsolution.vinafoodservice.cout.application.port.DeviseCout;
import ca.vinaitsolution.vinafoodservice.cout.application.port.OffresSite;
import ca.vinaitsolution.vinafoodservice.cout.application.requete.CoutVarianteRequete;
import ca.vinaitsolution.vinafoodservice.cout.application.requete.CoutsRecettesRequete;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.CompositionVue;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.CoutLotVue;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.CoutRecetteVue;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.FournisseurSiteVue;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.VarianteChiffreeVue;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.VarianteServieLueVue;
import ca.vinaitsolution.vinafoodservice.cout.domaine.service.CalculCoutRecette;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.Bornes;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.TypePlatId;

import java.time.LocalDate;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Chiffre des recettes au site et à la date (ADR 0116) : les fournisseurs du site, les denrées, les offres et les bornes sont lus
 * une fois pour toutes les recettes, puis chaque recette est chiffrée par le domaine. Partagé par l'écran du coût (une page), le
 * port publié {@link ca.vinaitsolution.vinafoodservice.cout.application.port.CoutsPublies} (des recettes nommées) et le port publié
 * {@link ca.vinaitsolution.vinafoodservice.cout.application.port.CoutsHistoriques} (plusieurs sites à la fois).
 */
public record ChiffrageDesRecettes(SourcesCout sources, BornesLecture bornes, CalculCoutRecette calcul, DeviseCout devise) {

    public ChiffrageDesRecettes {
        Objects.requireNonNull(sources, "sources");
        Objects.requireNonNull(bornes, "bornes");
        Objects.requireNonNull(calcul, "calcul");
        Objects.requireNonNull(devise, "devise");
    }

    /** Recettes actives parmi celles demandées, chiffrées ; une recette sans version active n'est pas rendue. */
    public List<CoutRecetteVue> chiffrer(LocataireId locataire, SiteId site, LocalDate jour, Set<UUID> recettes) {
        if (recettes.isEmpty()) {
            return List.of();
        }
        return chiffrerCompositions(locataire, site, jour, sources.compositions().desRecettes(locataire, recettes));
    }

    /** Page de recettes actives chiffrées au site et à la date des prix (écran du coût, VF-06). */
    public Page<CoutRecetteVue> chiffrerPage(CoutsRecettesRequete requete, LocalDate jour) {
        List<FournisseurSiteVue> fournisseurs = sources.fournisseurs().fournisseurs(requete.locataire(), requete.site(), jour);
        Page<CompositionVue> page = sources.compositions().actives(requete.locataire(), requete.typePlat(), requete.pagination());
        Chiffrage prepare = preparer(requete.locataire(), page.elements(), fournisseurs, jour);
        return page.convertir(composition -> prepare.chiffrer(composition, calcul));
    }

    /**
     * Composition effective d'une version, variante comprise, chiffrée avec son lot (VF-88) : les portions demandées, sinon celles de
     * base. Vide si la recette ou la version est inconnue.
     */
    public Optional<CoutLotVue> chiffrerVariante(CoutVarianteRequete requete, LocalDate jour) {
        return sources.compositions().variante(requete.locataire(), requete.variante()).map(lue -> preparer(requete.locataire(), List.of(lue),
                        sources.fournisseurs().fournisseurs(requete.locataire(), requete.site(), jour), jour)
                .chiffrerLot(lue, calcul, requete.portions().orElse(lue.portionsBase())));
    }

    /**
     * Variantes servies par un menu (VF-89, ADR 0204), au site et à la date des prix : relues sur la version active (une lecture
     * groupée), puis chiffrées comme les recettes, en une préparation pour toutes. Une variante qui ne s'applique pas n'a pas de coût.
     */
    public List<VarianteChiffreeVue> chiffrerVariantesServies(LocataireId locataire, SiteId site, LocalDate jour,
                                                              List<CompositionsCout.VarianteServie> variantes) {
        List<VarianteServieLueVue> lues = sources.compositions().variantesServies(locataire, variantes);
        List<CompositionVue> applicables = lues.stream().flatMap(lue -> lue.composition().stream()).toList();
        if (applicables.isEmpty()) {
            return lues.stream().map(lue -> new VarianteChiffreeVue(lue, Optional.empty())).toList();
        }
        Chiffrage chiffrage = preparer(locataire, applicables, sources.fournisseurs().fournisseurs(locataire, site, jour), jour);
        return lues.stream().map(lue -> new VarianteChiffreeVue(lue, lue.composition().map(composition -> chiffrage.chiffrer(composition,
                calcul)))).toList();
    }

    /** Chiffre des compositions déjà lues au site et à la date des prix. */
    private List<CoutRecetteVue> chiffrerCompositions(LocataireId locataire, SiteId site, LocalDate jour, List<CompositionVue> compositions) {
        if (compositions.isEmpty()) {
            return List.of();
        }
        Chiffrage chiffrage = preparer(locataire, compositions, sources.fournisseurs().fournisseurs(locataire, site, jour), jour);
        return compositions.stream().map(composition -> chiffrage.chiffrer(composition, calcul)).toList();
    }

    /**
     * Chiffre, site par site, des compositions déjà lues aux prix du jour, chaque site sur les offres de ses seuls fournisseurs (VF-81,
     * ADR 0163) : denrées, offres de l'union des fournisseurs et bornes sont lues une fois pour tous les sites. Un site sans
     * composition rend une liste vide.
     */
    public Map<SiteId, List<CoutRecetteVue>> chiffrerSites(LocataireId locataire, LocalDate jour, Map<SiteId, Set<FournisseurId>> fournisseurs,
                                                          Map<SiteId, List<CompositionVue>> compositions) {
        List<CompositionVue> toutes = compositions.values().stream().flatMap(List::stream).distinct().toList();
        if (toutes.isEmpty()) {
            return compositions.keySet().stream().collect(Collectors.toMap(Function.identity(), site -> List.of()));
        }
        List<FournisseurSiteVue> tous = fournisseurs.values().stream().flatMap(Set::stream).distinct()
                .map(fournisseur -> new FournisseurSiteVue(fournisseur.valeur(), Optional.empty())).toList();
        Chiffrage commun = preparer(locataire, toutes, tous, jour);
        Map<SiteId, List<CoutRecetteVue>> parSite = new LinkedHashMap<>();
        compositions.forEach((site, duSite) -> {
            Chiffrage chiffrage = commun.auxFournisseurs(fournisseurs.getOrDefault(site, Set.of()));
            parSite.put(site, duSite.stream().map(composition -> chiffrage.chiffrer(composition, calcul)).toList());
        });
        return parSite;
    }

    /** Denrées, offres des fournisseurs du site, noms des fournisseurs, bornes et devise de tenue du tenant pour ces compositions. */
    public Chiffrage preparer(LocataireId locataire, Collection<CompositionVue> compositions, List<FournisseurSiteVue> fournisseurs,
                             LocalDate jour) {
        Set<DenreeId> denrees = compositions.stream().flatMap(composition -> composition.ingredients().stream())
                .map(ingredient -> new DenreeId(ingredient.denreeId())).collect(Collectors.toSet());
        Map<FournisseurId, Optional<String>> noms = fournisseurs.stream().collect(Collectors.toMap(fournisseur -> new FournisseurId(fournisseur.id()),
                FournisseurSiteVue::nom));
        return new Chiffrage(sources.denrees().denrees(locataire, denrees),
                sources.offres().offres(locataire, new OffresSite.Criteres(noms.keySet(), denrees, jour)), noms,
                bornes.toutes(locataire).stream().collect(Collectors.toMap(lues -> new TypePlatId(lues.typePlatId()),
                        lues -> new Bornes(lues.borneBasse(), lues.borneHaute()))), devise.devise(locataire));
    }
}
