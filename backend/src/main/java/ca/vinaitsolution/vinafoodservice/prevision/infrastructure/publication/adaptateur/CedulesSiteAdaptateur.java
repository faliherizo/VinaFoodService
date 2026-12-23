package ca.vinaitsolution.vinafoodservice.prevision.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.CedulesSite;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.ContingentPresentVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.JourPresenceVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.RotationVue;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.Cedule;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.Contingent;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.CeduleRepository;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.ContingentRepository;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.service.PresencesSite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.ContingentId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Implémente le port publié : présences calculées par le domaine ({@link PresencesSite}) sur les cédules du site. Une cédule dont
 * le contingent n'est pas parmi les contingents lus (borne de 200) est ignorée plutôt que rendue sans nom.
 */
@Component
public class CedulesSiteAdaptateur implements CedulesSite {

    private final ContingentRepository contingents;
    private final CeduleRepository cedules;

    public CedulesSiteAdaptateur(ContingentRepository contingents, CeduleRepository cedules) {
        this.contingents = contingents;
        this.cedules = cedules;
    }

    @Override
    public List<RotationVue> rotations(LocataireId locataire, String siteId, LocalDate jour) {
        return site(siteId).map(site -> {
            Map<ContingentId, Contingent> connus = connus(locataire);
            return new PresencesSite(cedules.duSite(locataire, site)).enVigueur(jour).stream()
                    .filter(cedule -> connus.containsKey(cedule.contingent()))
                    .map(cedule -> rotation(cedule, connus.get(cedule.contingent()))).toList();
        }).orElse(List.of());
    }

    @Override
    public List<JourPresenceVue> presences(LocataireId locataire, String siteId, LocalDate du, LocalDate au) {
        return site(siteId).map(site -> jours(new PresencesSite(cedules.duSite(locataire, site)), connus(locataire), du, au))
                .orElse(List.of());
    }

    @Override
    @LectureComposeeBornee(borne = "≤ 200 sites ; contingents et cédules du tenant (plafonds de 200 et 1 000) lus une fois")
    public Map<String, List<JourPresenceVue>> presencesDesSites(LocataireId locataire, Set<String> sites, LocalDate du, LocalDate au) {
        Map<SiteId, String> lus = new LinkedHashMap<>();
        sites.forEach(texte -> site(texte).ifPresent(site -> lus.put(site, texte)));
        if (lus.isEmpty()) {
            return Map.of();
        }
        Map<ContingentId, Contingent> connus = connus(locataire);
        Map<SiteId, List<Cedule>> parSite = cedules.desSites(locataire, lus.keySet()).stream()
                .collect(Collectors.groupingBy(Cedule::site));
        Map<String, List<JourPresenceVue>> presences = new LinkedHashMap<>();
        lus.forEach((site, texte) -> presences.put(texte, jours(new PresencesSite(parSite.getOrDefault(site, List.of())), connus,
                du, au)));
        return presences;
    }

    private static List<JourPresenceVue> jours(PresencesSite presences, Map<ContingentId, Contingent> connus, LocalDate du,
                                               LocalDate au) {
        return du.datesUntil(au.plusDays(1)).map(jour -> new JourPresenceVue(jour, presences.presentes(jour).stream()
                .map(Cedule::contingent).filter(connus::containsKey).map(id -> present(connus.get(id))).toList())).toList();
    }

    private Map<ContingentId, Contingent> connus(LocataireId locataire) {
        return contingents.lister(locataire).stream().collect(Collectors.toMap(Contingent::id, Function.identity()));
    }

    private static RotationVue rotation(Cedule cedule, Contingent contingent) {
        return new RotationVue(contingent.id().valeur(), contingent.nom().valeur(), contingent.effectif().valeur(),
                cedule.rotation().joursPresents(), cedule.rotation().joursAbsents());
    }

    private static ContingentPresentVue present(Contingent contingent) {
        return new ContingentPresentVue(contingent.id().valeur(), contingent.nom().valeur(), contingent.effectif().valeur());
    }

    /** Un identifiant absent ou mal formé ne désigne aucun site (contrat du port) : vide, jamais une exception. */
    private static Optional<SiteId> site(String texte) {
        if (texte == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(new SiteId(UUID.fromString(texte)));
        } catch (IllegalArgumentException illisible) {
            return Optional.empty();
        }
    }
}
