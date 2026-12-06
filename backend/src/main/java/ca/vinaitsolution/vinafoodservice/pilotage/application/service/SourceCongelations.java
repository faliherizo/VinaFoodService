package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresSurveillance;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.InventaireAlertesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Alerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.NatureObjetAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAlerte;

import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Date limite du registre de congélation (EF-47, EF-44) : produits encore au congélateur dont la date limite est passée ou tombe
 * dans les N jours du seuil. Facteurs : date limite, jours restants, seuil, quantité restante, unité (absente : portions).
 */
public record SourceCongelations(InventaireAlertesPilotage inventaire) implements SourceAlertes {

    public SourceCongelations {
        Objects.requireNonNull(inventaire, "inventaire");
    }

    @Override
    public String code() {
        return "CONGELATIONS";
    }

    @Override
    public TypeAlerte type() {
        return TypeAlerte.DATE_LIMITE;
    }

    @Override
    public Set<String> permissions() {
        return Set.of(LECTURE_INVENTAIRE);
    }

    @Override
    public List<Alerte> alertes(ContexteAlertes contexte) {
        int seuil = contexte.seuil(type());
        return inventaire.congelations(contexte.locataire(), new CriteresSurveillance.Echeances(contexte.site().id(),
                        contexte.aujourdhui().plusDays(seuil))).stream()
                .map(congelation -> AlertesEcheances.alerte(new AlertesEcheances.Visee(type(), NatureObjetAlerte.CONGELATION), congelation, contexte,
                        AlertesEcheances.facteurs(congelation, FacteursAlerte.DATE_LIMITE, contexte)
                                .entier(FacteursAlerte.SEUIL_JOURS, seuil))).toList();
    }
}
