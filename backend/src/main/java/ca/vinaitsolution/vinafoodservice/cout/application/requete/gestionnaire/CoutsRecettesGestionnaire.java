package ca.vinaitsolution.vinafoodservice.cout.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.port.OffresSite;
import ca.vinaitsolution.vinafoodservice.cout.application.service.Chiffrage;
import ca.vinaitsolution.vinafoodservice.cout.application.service.ContexteLecture;
import ca.vinaitsolution.vinafoodservice.cout.application.requete.CoutsRecettesRequete;
import ca.vinaitsolution.vinafoodservice.cout.application.service.SourcesCout;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.CompositionVue;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.CoutRecetteVue;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.FournisseurSiteVue;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.Bornes;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.TypePlatId;
import ca.vinaitsolution.vinafoodservice.cout.domaine.exception.SiteCoutIntrouvable;
import ca.vinaitsolution.vinafoodservice.cout.application.port.BornesLecture;
import ca.vinaitsolution.vinafoodservice.cout.domaine.service.CalculCoutRecette;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.FournisseurId;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Coûts de revient des recettes actives à un site de la portée et à une date des prix (VF-06, CA-2 à CA-7) : une page de recettes,
 * leurs denrées, les offres des fournisseurs du site et les bornes du tenant sont lues une fois chacune, puis chaque recette est
 * chiffrée par le domaine.
 */
public class CoutsRecettesGestionnaire {

    private final SourcesCout sources;
    private final BornesLecture bornes;
    private final CalculCoutRecette calcul;
    private final ContexteLecture contexte;

    public CoutsRecettesGestionnaire(SourcesCout sources, BornesLecture bornes, CalculCoutRecette calcul,
                                     ContexteLecture contexte) {
        this.sources = sources;
        this.bornes = bornes;
        this.calcul = calcul;
        this.contexte = contexte;
    }

    /** @throws SiteCoutIntrouvable si le site est hors de la portée de lecture des coûts, inconnu ou d'un autre tenant */
    public Page<CoutRecetteVue> traiter(CoutsRecettesRequete requete) {
        contexte.exigerSite(requete.locataire(), requete.site());
        LocalDate jour = contexte.jour(requete.jour());
        List<FournisseurSiteVue> fournisseurs = sources.fournisseurs().fournisseurs(requete.locataire(), requete.site(), jour);
        Page<CompositionVue> page = sources.compositions().actives(requete.locataire(), requete.typePlat(), requete.pagination());
        Chiffrage chiffrage = chiffrage(requete.locataire(), page, fournisseurs, jour);
        return page.convertir(composition -> chiffrage.chiffrer(composition, calcul));
    }

    private Chiffrage chiffrage(LocataireId locataire, Page<CompositionVue> page, List<FournisseurSiteVue> fournisseurs, LocalDate jour) {
        Set<DenreeId> denrees = page.elements().stream().flatMap(composition -> composition.ingredients().stream())
                .map(ingredient -> new DenreeId(ingredient.denreeId())).collect(Collectors.toSet());
        Map<FournisseurId, Optional<String>> noms = fournisseurs.stream().collect(Collectors.toMap(fournisseur -> new FournisseurId(fournisseur.id()),
                FournisseurSiteVue::nom));
        return new Chiffrage(sources.denrees().denrees(locataire, denrees),
                sources.offres().offres(locataire, new OffresSite.Criteres(noms.keySet(), denrees, jour)), noms,
                bornes.toutes(locataire).stream().collect(Collectors.toMap(lues -> new TypePlatId(lues.typePlatId()),
                        lues -> new Bornes(lues.borneBasse(), lues.borneHaute()))));
    }
}
