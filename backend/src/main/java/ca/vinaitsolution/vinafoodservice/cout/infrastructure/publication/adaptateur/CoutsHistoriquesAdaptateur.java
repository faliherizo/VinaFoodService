package ca.vinaitsolution.vinafoodservice.cout.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.port.CompositionsDateesCout;
import ca.vinaitsolution.vinafoodservice.cout.application.port.CoutsHistoriques;
import ca.vinaitsolution.vinafoodservice.cout.application.port.FournisseursDesSites;
import ca.vinaitsolution.vinafoodservice.cout.application.service.ChiffrageDesRecettes;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.CompositionVue;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.CoutPublieVue;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.SiteId;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Implémente le port publié des coûts datés : les versions en vigueur au jour de la version, lues une fois pour l'union des recettes,
 * chiffrées aux prix du jour des prix pour chaque site sur les offres de ses fournisseurs, lus une fois pour tous les sites (VF-81).
 */
@Component
public class CoutsHistoriquesAdaptateur implements CoutsHistoriques {

    private final CompositionsDateesCout compositions;
    private final FournisseursDesSites fournisseurs;
    private final ChiffrageDesRecettes chiffrage;

    public CoutsHistoriquesAdaptateur(CompositionsDateesCout compositions, FournisseursDesSites fournisseurs,
                                      ChiffrageDesRecettes chiffrage) {
        this.compositions = compositions;
        this.fournisseurs = fournisseurs;
        this.chiffrage = chiffrage;
    }

    @Override
    @LectureComposeeBornee(borne = "≤ 200 sites, ≤ 500 recettes distinctes ; chaque source lue une fois pour tous les sites")
    public Map<UUID, List<CoutPublieVue>> coutsDesSites(LocataireId locataire, DemandeSites demande) {
        Set<UUID> toutes = demande.toutes();
        if (toutes.isEmpty()) {
            return demande.recettes().keySet().stream().collect(Collectors.toMap(Function.identity(), site -> List.of()));
        }
        Map<UUID, CompositionVue> enVigueur = compositions.enVigueur(locataire, toutes, demande.jourVersion()).stream()
                .collect(Collectors.toMap(CompositionVue::recetteId, Function.identity()));
        Map<SiteId, List<CompositionVue>> parSite = new LinkedHashMap<>();
        demande.recettes().forEach((site, recettes) -> parSite.put(new SiteId(site), recettes.stream().map(enVigueur::get)
                .filter(Objects::nonNull).toList()));
        Map<UUID, List<CoutPublieVue>> couts = new LinkedHashMap<>();
        chiffrage.chiffrerSites(locataire, demande.jourPrix(), fournisseurs.fournisseurs(locataire, parSite.keySet(), demande.jourPrix()),
                parSite).forEach((site, chiffres) -> couts.put(site.valeur(), chiffres.stream().map(CoutsPubliesAdaptateur::publie).toList()));
        return couts;
    }
}
