package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.EcheanceAlerteVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.politique.PolitiqueGraviteAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Alerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.NatureObjetAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAlerte;

import java.math.BigDecimal;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

/** Alerte d'un objet à échéance (lot, produit congelé, surplus) : gravité selon l'échéance, facteurs communs, repère = échéance. */
final class AlertesEcheances {

    private AlertesEcheances() {
    }

    /** Facteurs communs : échéance (sous son code), jours restants (négatifs : dépassée), quantité restante et unité. */
    static FacteursAlerte facteurs(EcheanceAlerteVue objet, String codeEcheance, ContexteAlertes contexte) {
        return new FacteursAlerte().date(codeEcheance, objet.echeance())
                .entier(FacteursAlerte.JOURS_RESTANTS, ChronoUnit.DAYS.between(contexte.aujourdhui(), objet.echeance()))
                .nombre(FacteursAlerte.QUANTITE_RESTANTE, objet.quantite())
                .texte(FacteursAlerte.UNITE, contexte.unite(objet.uniteId()));
    }

    /** Type de l'alerte et nature de son objet. */
    record Visee(TypeAlerte type, NatureObjetAlerte nature) {
    }

    static Alerte alerte(Visee visee, EcheanceAlerteVue objet, ContexteAlertes contexte, Lieu lieu) {
        return new Alerte(new Alerte.Constat(visee.type(), PolitiqueGraviteAlertes.selonEcheance(objet.echeance(), contexte.aujourdhui()),
                objet.echeance().toString()), lieu.site(), new Alerte.Objet(visee.nature(), objet.id(), objet.nom()),
                Optional.of(objet.echeance()), lieu.facteurs().liste());
    }

    /** Site de l'objet et facteurs de son alerte. */
    record Lieu(UUID site, FacteursAlerte facteurs) {
    }

    /** Objets à échéance lus pour tous les sites du contexte, chacun avec son site, dans l'ordre des sites. */
    static Stream<Map.Entry<UUID, EcheanceAlerteVue>> parSite(Map<UUID, List<EcheanceAlerteVue>> lus, ContexteAlertes contexte) {
        return contexte.sites().stream().flatMap(site -> lus.getOrDefault(site.id(), List.of()).stream()
                .map(objet -> Map.entry(site.id(), objet)));
    }

    static BigDecimal seuil(int seuil) {
        return BigDecimal.valueOf(seuil);
    }
}
