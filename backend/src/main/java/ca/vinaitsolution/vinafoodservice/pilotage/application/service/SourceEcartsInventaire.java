package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresSurveillance;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.InventaireAlertesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.PositionAlerteVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.politique.PolitiqueGraviteAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Alerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.NatureObjetAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAlerte;

import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Écart significatif d'inventaire (EF-47, VF-11, EF-33) : denrées dont le compte de la dernière prise terminée s'écarte du théorique
 * d'alors d'au moins le seuil du tenant, en pourcentage (critique au double). Repère : l'instant du compte — une nouvelle prise
 * ouvre une nouvelle alerte. Facteurs : écart, seuil, quantité comptée, jour du compte (jour civil du fuseau de la plateforme,
 * ADR 0198), stock théorique, unité.
 */
public record SourceEcartsInventaire(InventaireAlertesPilotage inventaire, ZoneId fuseau) implements SourceAlertes {

    public SourceEcartsInventaire {
        Objects.requireNonNull(inventaire, "inventaire");
        Objects.requireNonNull(fuseau, "fuseau");
    }

    @Override
    public String code() {
        return "ECARTS_INVENTAIRE";
    }

    @Override
    public TypeAlerte type() {
        return TypeAlerte.ECART;
    }

    @Override
    public Set<String> permissions() {
        return Set.of(LECTURE_INVENTAIRE);
    }

    @Override
    public List<Alerte> alertes(ContexteAlertes contexte) {
        int seuil = contexte.seuil(type());
        Map<UUID, List<PositionAlerteVue>> lues = inventaire.positions(contexte.locataire(), new CriteresSurveillance.Positions(
                contexte.identifiants(), Set.of(), Optional.of(seuil)));
        return contexte.sites().stream().flatMap(site -> lues.getOrDefault(site.id(), List.of()).stream()
                .flatMap(position -> alerte(site.id(), position, seuil, contexte).stream())).toList();
    }

    private Optional<Alerte> alerte(UUID site, PositionAlerteVue position, int seuil, ContexteAlertes contexte) {
        return position.dernierCompte().flatMap(compte -> compte.ecartPourcentage().flatMap(ecart ->
                PolitiqueGraviteAlertes.selonEcart(ecart, seuil).map(gravite -> new Alerte(
                        new Alerte.Constat(type(), gravite, compte.le().toString()), site,
                        new Alerte.Objet(NatureObjetAlerte.DENREE, position.denreeId(), position.nom()), Optional.empty(),
                        facteurs(position, compte, seuil, contexte)))));
    }

    private List<Alerte.Facteur> facteurs(PositionAlerteVue position, PositionAlerteVue.Compte compte, int seuil,
                                                 ContexteAlertes contexte) {
        return new FacteursAlerte().nombre(FacteursAlerte.ECART_POURCENTAGE, compte.ecartPourcentage().orElseThrow()).entier(FacteursAlerte.SEUIL_POURCENTAGE, seuil)
                .nombre(FacteursAlerte.QUANTITE_COMPTEE, compte.quantite())
                .date(FacteursAlerte.COMPTE_LE, compte.le().atZone(fuseau).toLocalDate())
                .nombre(FacteursAlerte.STOCK_THEORIQUE, position.theorique())
                .texte(FacteursAlerte.UNITE, contexte.unite(Optional.of(position.uniteId()))).liste();
    }
}
