package ca.vinaitsolution.vinafoodservice.commun.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.port.DonneesExclues;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.DonneeExclueVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Données exclues des calculs en mémoire, par tenant ; même contrat que l'adaptateur du pilotage. */
public class DonneesExcluesMemoire implements DonneesExclues {

    private final Map<LocataireId, List<DonneeExclueVue>> parTenant = new HashMap<>();
    /** Lectures reçues, dans l'ordre. */
    public final List<Demande> demandes = new ArrayList<>();

    public synchronized DonneesExcluesMemoire exclure(LocataireId locataire, DonneeExclueVue donnee) {
        parTenant.computeIfAbsent(locataire, cle -> new ArrayList<>()).add(donnee);
        return this;
    }

    @Override
    public synchronized List<DonneeExclueVue> exclues(LocataireId locataire, Demande demande) {
        demandes.add(demande);
        List<DonneeExclueVue> lues = parTenant.getOrDefault(locataire, List.of()).stream()
                .filter(donnee -> demande.sites().contains(donnee.site()) && !donnee.jour().isBefore(demande.du())
                        && !donnee.jour().isAfter(demande.au())).distinct().toList();
        if (lues.size() > EXCLUSIONS_MAX) {
            throw new IllegalArgumentException("au plus " + EXCLUSIONS_MAX + " données exclues par lecture");
        }
        return lues;
    }
}
