package ca.vinaitsolution.vinafoodservice.finance.application.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.PartBudget;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.port.PrestatairesFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.port.SitesFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.PrestataireSiteFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ReferencesBudgetsVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Sites de la portée (tout le tenant si vide), par code, avec le prestataire qui dessert chacun ce jour-là ; pour une personne rattachée
 * à un prestataire, seulement ce prestataire, jamais un autre qui desservirait le même site (ADR 0195).
 */
public record SitesBudgets(SitesFinance sites, PrestatairesFinance prestataires) {

    public List<ReferencesBudgetsVue.SiteReferenceVue> sites(LocataireId locataire, Optional<Set<SiteId>> portee, PartBudget part,
                                                             LocalDate jour) {
        Map<UUID, PrestataireSiteFinanceVue> parSite = prestataires.prestataires(locataire, jour).stream()
                .filter(dessert -> part.voit(dessert.prestataireId()))
                .collect(Collectors.toMap(PrestataireSiteFinanceVue::siteId, Function.identity(), (premier, second) -> premier));
        return sites.sites(locataire).stream().filter(site -> portee.map(ids -> ids.contains(new SiteId(site.id()))).orElse(true))
                .map(site -> new ReferencesBudgetsVue.SiteReferenceVue(site.id(), site.code(), site.nom(),
                        Optional.ofNullable(parSite.get(site.id()))))
                .toList();
    }

    /** Nom de chaque site du tenant, pour nommer les lignes des listes. */
    public Map<UUID, String> noms(LocataireId locataire) {
        return sites.sites(locataire).stream().collect(Collectors.toMap(site -> site.id(), site -> site.nom(), (premier, second) -> premier));
    }
}
