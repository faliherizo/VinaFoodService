package ca.vinaitsolution.vinafoodservice.pilotage.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresFenetre;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.AchatsPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AchatPilotageVue;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Doublure mémoire des achats vus du pilotage : mêmes agrégats que l'adaptateur (contrat {@link AchatsPilotageContrat}). */
public final class AchatsPilotageMemoire implements AchatsPilotage {

    private final List<Ecriture> recus = new ArrayList<>();
    private final Map<List<UUID>, UUID> familles = new HashMap<>();

    private record Ecriture(LocataireId locataire, AchatsPilotageContrat.Recu recu) {
    }

    public void recevoir(LocataireId locataire, AchatsPilotageContrat.Recu recu) {
        recus.add(new Ecriture(locataire, recu));
    }

    public void classer(LocataireId locataire, UUID denree, UUID famille) {
        familles.put(List.of(locataire.valeur(), denree), famille);
    }

    @Override
    public List<AchatPilotageVue> achats(LocataireId locataire, CriteresFenetre fenetre) {
        Map<List<UUID>, BigDecimal> montants = new LinkedHashMap<>();
        recus.stream().filter(ecriture -> ecriture.locataire().equals(locataire)).map(Ecriture::recu)
                .filter(recu -> fenetre.sites().contains(recu.site()) && !recu.livreeLe().isBefore(fenetre.periode().debut())
                        && !recu.livreeLe().isAfter(fenetre.periode().fin()))
                .forEach(recu -> montants.merge(List.of(recu.site(), recu.fournisseur(), recu.denree()),
                        recu.gardee().multiply(recu.prix()), BigDecimal::add));
        return montants.entrySet().stream().map(entree -> new AchatPilotageVue(entree.getKey().get(0),
                new AchatPilotageVue.Provenance(entree.getKey().get(1), Optional.ofNullable(familles.get(List.of(locataire.valeur(),
                        entree.getKey().get(2))))), new AchatPilotageVue.Denree(entree.getKey().get(2), "Denrée"), entree.getValue()))
                .toList();
    }
}
