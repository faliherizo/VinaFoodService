package ca.vinaitsolution.vinafoodservice.pilotage.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresSaisiesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.ValorisationInventairePilotage;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/** Doublure mémoire de la valorisation de l'inventaire (contrat {@link ValorisationInventairePilotageContrat}). */
public final class ValorisationInventairePilotageMemoire implements ValorisationInventairePilotage {

    private static final Set<String> CONSOMMATIONS = Set.of("SORTIE_PRODUCTION", "PERTE");

    private final List<Ecriture> mouvements = new ArrayList<>();

    private record Ecriture(LocataireId locataire, ValorisationInventairePilotageContrat.Mouvement mouvement) {
    }

    public void inscrire(LocataireId locataire, ValorisationInventairePilotageContrat.Mouvement mouvement) {
        mouvements.add(new Ecriture(locataire, mouvement));
    }

    @Override
    public Map<UUID, BigDecimal> valeurs(LocataireId locataire, Set<UUID> sites, Instant jusqua) {
        return sommer(locataire, sites, mouvement -> mouvement.survenuLe().isBefore(jusqua), false);
    }

    @Override
    public Map<UUID, BigDecimal> consommations(LocataireId locataire, CriteresSaisiesPilotage criteres) {
        return sommer(locataire, criteres.sites(), mouvement -> CONSOMMATIONS.contains(mouvement.nature())
                && !mouvement.survenuLe().isBefore(criteres.depuis()) && mouvement.survenuLe().isBefore(criteres.jusqua()), true);
    }

    private Map<UUID, BigDecimal> sommer(LocataireId locataire, Set<UUID> sites,
                                         Predicate<ValorisationInventairePilotageContrat.Mouvement> retenu, boolean opposee) {
        Map<UUID, BigDecimal> parSite = new LinkedHashMap<>();
        mouvements.stream().filter(ecriture -> ecriture.locataire().equals(locataire)).map(Ecriture::mouvement)
                .filter(mouvement -> sites.contains(mouvement.site()) && retenu.test(mouvement))
                .forEach(mouvement -> parSite.merge(mouvement.site(), opposee ? mouvement.valeur().negate() : mouvement.valeur(),
                        BigDecimal::add));
        return parSite;
    }
}
