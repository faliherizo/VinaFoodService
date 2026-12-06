package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.DenreesInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.SurveillanceInventairePubliee;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.AnalysePositions;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.LecturesInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.LecturesLots;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.CongelationEcheancePublieVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.DenreeInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.DernierComptageVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.LotEcheancePublieVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.LotLuVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.PositionDenreeVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.PositionSurveilleeVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.PositionVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SeuilEcart;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;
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
 * Ce que l'inventaire de plusieurs sites donne à surveiller (VF-14), lu par les ports de lecture du module en une requête par source
 * (VF-34b, ADR 0163) : lots à échéance et registre de congélation (par site, les premiers à échéance), positions rapprochées du
 * dernier compte par la même analyse que la synthèse ; les noms des denrées sont lus une fois pour tous les sites.
 */
@Component
public class SurveillanceInventairePublieeAdaptateur implements SurveillanceInventairePubliee {

    private final LecturesLots lots;
    private final LecturesInventaire lectures;
    private final DenreesInventaire denrees;

    public SurveillanceInventairePublieeAdaptateur(LecturesLots lots, LecturesInventaire lectures, DenreesInventaire denrees) {
        this.lots = lots;
        this.lectures = lectures;
        this.denrees = denrees;
    }

    @Override
    @LectureComposeeBornee(borne = "≤ 200 sites ; par site, ≤ 100 lots, les premiers périmés")
    public Map<String, List<LotEcheancePublieVue>> lotsAEcheance(LocataireId locataire, Set<String> sites, LocalDate auPlusTard) {
        Map<SiteId, List<LotLuVue>> aEcheance = lots.lots().lotsAEcheance(locataire, sites(sites), auPlusTard, ECHEANCES_MAX);
        Map<DenreeId, DenreeInventaireVue> connues = noms(locataire, aEcheance.values().stream().flatMap(List::stream)
                .map(LotLuVue::denreeId).toList());
        return parSite(aEcheance, lot -> new LotEcheancePublieVue(lot.id(), lot.denreeId(), nom(connues, lot.denreeId()),
                lot.numero(), lot.peremption().orElseThrow(), new LotEcheancePublieVue.Quantite(lot.restant(), lot.uniteId())));
    }

    @Override
    @LectureComposeeBornee(borne = "≤ 200 sites ; par site, ≤ 100 inscriptions du registre, les premières à échéance")
    public Map<String, List<CongelationEcheancePublieVue>> congelationsAEcheance(LocataireId locataire, Set<String> sites,
                                                                                LocalDate auPlusTard) {
        return parSite(lots.congelations().congelationsAEcheance(locataire, sites(sites), auPlusTard, ECHEANCES_MAX),
                inscription -> new CongelationEcheancePublieVue(inscription.id(), inscription.produit().nom(),
                        inscription.conservation().utiliserAuPlusTard(), inscription.quantites().restante(),
                        inscription.quantites().uniteId()));
    }

    @Override
    @LectureComposeeBornee(borne = "≤ 200 sites ; par site, ≤ 6 000 positions et derniers comptes")
    public Map<String, List<PositionSurveilleeVue>> positions(LocataireId locataire, Set<String> sites, Selection selection) {
        Set<SiteId> lus = sites(sites);
        Map<SiteId, List<PositionVue>> positions = lectures.mouvements().positionsDesSites(locataire, lus);
        Map<SiteId, List<DernierComptageVue>> comptages = lectures.prises().derniersComptagesDesSites(locataire, lus);
        Map<SiteId, AnalysePositions> analyses = new LinkedHashMap<>();
        Map<SiteId, List<PositionVue>> retenues = new LinkedHashMap<>();
        positions.forEach((site, duSite) -> {
            AnalysePositions analyse = AnalysePositions.de(duSite, comptages.getOrDefault(site, List.of()), SeuilEcart.PAR_DEFAUT);
            analyses.put(site, analyse);
            retenues.put(site, analyse.positions().stream().filter(position -> selection.denrees().contains(position.denreeId())
                    || ecartAtteint(analyse.constate(position.denreeId()), selection)).toList());
        });
        Map<DenreeId, DenreeInventaireVue> connues = noms(locataire, retenues.values().stream().flatMap(List::stream)
                .map(PositionVue::denreeId).toList());
        Map<String, List<PositionSurveilleeVue>> rendues = new LinkedHashMap<>();
        retenues.forEach((site, duSite) -> rendues.put(site.valeur().toString(), duSite.stream()
                .filter(position -> connues.containsKey(new DenreeId(position.denreeId())))
                .map(position -> vue(position, connues.get(new DenreeId(position.denreeId())), analyses.get(site))).toList()));
        return rendues;
    }

    private static <T, R> Map<String, List<R>> parSite(Map<SiteId, List<T>> lignes, Function<T, R> traduction) {
        Map<String, List<R>> rendues = new LinkedHashMap<>();
        lignes.forEach((site, duSite) -> rendues.put(site.valeur().toString(), duSite.stream().map(traduction).toList()));
        return rendues;
    }

    private static boolean ecartAtteint(Optional<PositionDenreeVue.ComptageConstate> constate, Selection selection) {
        return selection.ecartMinimumPourcentage().flatMap(minimum -> constate.flatMap(PositionDenreeVue.ComptageConstate::ecartPourcentage)
                .filter(pourcentage -> pourcentage.abs().compareTo(minimum) >= 0)).isPresent();
    }

    private static PositionSurveilleeVue vue(PositionVue position, DenreeInventaireVue denree, AnalysePositions analyse) {
        return new PositionSurveilleeVue(position.denreeId(), denree.nom(), denree.conversions().unitePrincipale().valeur(),
                position.quantite(), analyse.constate(position.denreeId()).map(constate -> new PositionSurveilleeVue.Compte(
                constate.quantite(), constate.le(), constate.ecart(), constate.ecartPourcentage())));
    }

    private Map<DenreeId, DenreeInventaireVue> noms(LocataireId locataire, List<UUID> identifiants) {
        if (identifiants.isEmpty()) {
            return Map.of();
        }
        return denrees.denrees(locataire, identifiants.stream().map(DenreeId::new).collect(Collectors.toSet()));
    }

    private static String nom(Map<DenreeId, DenreeInventaireVue> connues, UUID denree) {
        return Optional.ofNullable(connues.get(new DenreeId(denree))).map(DenreeInventaireVue::nom).orElse("");
    }

    /** Sites lisibles en UUID ; un identifiant mal formé ne désigne aucun site (contrat du port) : ignoré, jamais une exception. */
    private static Set<SiteId> sites(Set<String> sites) {
        return sites.stream().flatMap(texte -> site(texte).stream()).collect(Collectors.toSet());
    }

    private static Optional<SiteId> site(String texte) {
        try {
            return Optional.of(new SiteId(UUID.fromString(texte)));
        } catch (IllegalArgumentException malForme) {
            return Optional.empty();
        }
    }
}
