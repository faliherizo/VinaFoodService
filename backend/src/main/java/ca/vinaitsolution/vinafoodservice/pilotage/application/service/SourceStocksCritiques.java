package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresSurveillance;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.InventaireAlertesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.PositionAlerteVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.politique.PolitiqueGraviteAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Alerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.NatureObjetAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAlerte;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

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
        Map<UUID, BigDecimal> niveaux = contexte.parametres().niveauxDuSite(contexte.site().id());
        if (niveaux.isEmpty()) {
            return List.of();
        }
        int marge = contexte.seuil(type());
        return inventaire.positions(contexte.locataire(), new CriteresSurveillance.Positions(contexte.site().id(), niveaux.keySet(),
                        Optional.empty())).stream().filter(position -> niveaux.containsKey(position.denreeId()))
                .flatMap(position -> alerte(position, niveaux.get(position.denreeId()), marge, contexte).stream()).toList();
    }

    private Optional<Alerte> alerte(PositionAlerteVue position, BigDecimal niveau, int marge, ContexteAlertes contexte) {
        return PolitiqueGraviteAlertes.selonNiveau(position.theorique(), niveau, marge).map(gravite -> new Alerte(
                new Alerte.Constat(type(), gravite, contexte.aujourdhui().toString()), contexte.site().id(),
                new Alerte.Objet(NatureObjetAlerte.DENREE, position.denreeId(), position.nom()), Optional.empty(),
                new FacteursAlerte().nombre(FacteursAlerte.STOCK_THEORIQUE, position.theorique())
                        .nombre(FacteursAlerte.NIVEAU_CRITIQUE, niveau).entier(FacteursAlerte.MARGE_POURCENTAGE, marge)
                        .texte(FacteursAlerte.UNITE, contexte.unite(Optional.of(position.uniteId()))).liste()));
    }
}
