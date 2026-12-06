package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresSurveillance;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.InventaireAlertesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.PositionAlerteVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.politique.PolitiqueGraviteAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Alerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.NatureObjetAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAlerte;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Inventaire critique (EF-47, VF-11) : denrées dont le stock théorique est au niveau critique fixé par le tenant (pour le site, ou
 * pour tous) ou en dessous — critique —, ou dans la marge du seuil au-dessus — avertissement. Une denrée jamais entrée au site
 * n'y est pas suivie. Repère : le jour, l'alerte se renouvelle chaque jour tant que le stock reste bas. Facteurs : stock théorique,
 * niveau critique, marge, unité.
 */
public record SourceStocksCritiques(InventaireAlertesPilotage inventaire) implements SourceAlertes {

    public SourceStocksCritiques {
        Objects.requireNonNull(inventaire, "inventaire");
    }

    @Override
    public String code() {
        return "STOCKS_CRITIQUES";
    }

    @Override
    public TypeAlerte type() {
        return TypeAlerte.INVENTAIRE_CRITIQUE;
    }

    @Override
    public Set<String> permissions() {
        return Set.of(LECTURE_INVENTAIRE);
    }

    @Override
    public List<Alerte> alertes(ContexteAlertes contexte) {
        Map<UUID, Map<UUID, BigDecimal>> niveaux = new LinkedHashMap<>();
        contexte.sites().forEach(site -> {
            Map<UUID, BigDecimal> duSite = contexte.parametres().niveauxDuSite(site.id());
            if (!duSite.isEmpty()) {
                niveaux.put(site.id(), duSite);
            }
        });
        if (niveaux.isEmpty()) {
            return List.of();
        }
        int marge = contexte.seuil(type());
        Set<UUID> suivies = niveaux.values().stream().flatMap(duSite -> duSite.keySet().stream()).collect(Collectors.toSet());
        Map<UUID, List<PositionAlerteVue>> lues = inventaire.positions(contexte.locataire(), new CriteresSurveillance.Positions(
                niveaux.keySet(), suivies, Optional.empty()));
        return niveaux.entrySet().stream().flatMap(site -> lues.getOrDefault(site.getKey(), List.of()).stream()
                .filter(position -> site.getValue().containsKey(position.denreeId()))
                .flatMap(position -> alerte(new Suivi(site.getKey(), position, site.getValue().get(position.denreeId())), marge, contexte)
                        .stream())).toList();
    }

    /** Position d'une denrée suivie à un site et son niveau critique. */
    private record Suivi(UUID site, PositionAlerteVue position, BigDecimal niveau) {
    }

    private Optional<Alerte> alerte(Suivi suivi, int marge, ContexteAlertes contexte) {
        PositionAlerteVue position = suivi.position();
        BigDecimal niveau = suivi.niveau();
        return PolitiqueGraviteAlertes.selonNiveau(position.theorique(), niveau, marge).map(gravite -> new Alerte(
                new Alerte.Constat(type(), gravite, contexte.aujourdhui().toString()), suivi.site(),
                new Alerte.Objet(NatureObjetAlerte.DENREE, position.denreeId(), position.nom()), Optional.empty(),
                new FacteursAlerte().nombre(FacteursAlerte.STOCK_THEORIQUE, position.theorique())
                        .nombre(FacteursAlerte.NIVEAU_CRITIQUE, niveau).entier(FacteursAlerte.MARGE_POURCENTAGE, marge)
                        .texte(FacteursAlerte.UNITE, contexte.unite(Optional.of(position.uniteId()))).liste()));
    }
}
