package ca.vinaitsolution.vinafoodservice.cout.application.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.port.BornesLecture;
import ca.vinaitsolution.vinafoodservice.cout.application.port.OffresSite;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.CompositionVue;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.CoutRecetteVue;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.FournisseurSiteVue;
import ca.vinaitsolution.vinafoodservice.cout.domaine.service.CalculCoutRecette;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.Bornes;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.TypePlatId;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Chiffre des recettes au site et à la date (ADR 0116) : les fournisseurs du site, les denrées, les offres et les bornes sont lus
 * une fois pour toutes les recettes, puis chaque recette est chiffrée par le domaine. Partagé par l'écran du coût (une page) et le
 * port publié {@link ca.vinaitsolution.vinafoodservice.cout.application.port.CoutsPublies} (des recettes nommées).
 */
public record ChiffrageDesRecettes(SourcesCout sources, BornesLecture bornes, CalculCoutRecette calcul) {

    public ChiffrageDesRecettes {
        Objects.requireNonNull(sources, "sources");
        Objects.requireNonNull(bornes, "bornes");
        Objects.requireNonNull(calcul, "calcul");
    }

    /** Recettes actives parmi celles demandées, chiffrées ; une recette sans version active n'est pas rendue. */
    public List<CoutRecetteVue> chiffrer(LocataireId locataire, SiteId site, LocalDate jour, Set<UUID> recettes) {
        if (recettes.isEmpty()) {
            return List.of();
        }
        return chiffrerCompositions(locataire, site, jour, sources.compositions().desRecettes(locataire, recettes));
    }

    /**
     * Chiffre des compositions déjà lues (VF-24 : version en vigueur à une autre date que celle des prix) au site et à la date des
     * prix.
     */
    public List<CoutRecetteVue> chiffrerCompositions(LocataireId locataire, SiteId site, LocalDate jour, List<CompositionVue> compositions) {
        if (compositions.isEmpty()) {
            return List.of();
        }
        Chiffrage chiffrage = preparer(locataire, compositions, sources.fournisseurs().fournisseurs(locataire, site, jour), jour);
        return compositions.stream().map(composition -> chiffrage.chiffrer(composition, calcul)).toList();
    }

    /** Denrées, offres des fournisseurs du site, noms des fournisseurs et bornes du tenant pour ces compositions. */
    public Chiffrage preparer(LocataireId locataire, Collection<CompositionVue> compositions, List<FournisseurSiteVue> fournisseurs,
                             LocalDate jour) {
        Set<DenreeId> denrees = compositions.stream().flatMap(composition -> composition.ingredients().stream())
                .map(ingredient -> new DenreeId(ingredient.denreeId())).collect(Collectors.toSet());
        Map<FournisseurId, Optional<String>> noms = fournisseurs.stream().collect(Collectors.toMap(fournisseur -> new FournisseurId(fournisseur.id()),
                FournisseurSiteVue::nom));
        return new Chiffrage(sources.denrees().denrees(locataire, denrees),
                sources.offres().offres(locataire, new OffresSite.Criteres(noms.keySet(), denrees, jour)), noms,
                bornes.toutes(locataire).stream().collect(Collectors.toMap(lues -> new TypePlatId(lues.typePlatId()),
                        lues -> new Bornes(lues.borneBasse(), lues.borneHaute()))));
    }
}
