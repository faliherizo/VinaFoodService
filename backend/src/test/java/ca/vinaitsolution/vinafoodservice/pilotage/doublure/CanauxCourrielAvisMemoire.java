package ca.vinaitsolution.vinafoodservice.pilotage.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.entite.CanalCourrielAvis;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.CanauxCourrielAvisRepository;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.PlafondCourrielsAvis;

import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Canaux courriel des avis en mémoire (VF-59) : copies, comme en base ; un canal par personne et par tenant. */
public final class CanauxCourrielAvisMemoire implements CanauxCourrielAvisRepository {

    private final Map<LocataireId, Map<String, CanalCourrielAvis>> parTenant = new HashMap<>();
    private final Map<LocataireId, PlafondCourrielsAvis> plafonds = new HashMap<>();

    @Override
    public Optional<CanalCourrielAvis> charger(LocataireId locataire, String destinataire) {
        return Optional.ofNullable(parTenant.getOrDefault(locataire, Map.of()).get(destinataire)).map(CanauxCourrielAvisMemoire::copie);
    }

    @Override
    public List<CanalCourrielAvis> consentisPourEnvoi(LocataireId locataire, Set<String> destinataires) {
        if (destinataires.size() > DESTINATAIRES_MAX) {
            throw new IllegalArgumentException("au plus " + DESTINATAIRES_MAX + " destinataires par passage : " + destinataires.size());
        }
        return parTenant.getOrDefault(locataire, Map.of()).values().stream().filter(canal -> destinataires.contains(canal.destinataire()))
                .filter(CanalCourrielAvis::estConsenti).sorted(Comparator.comparing(CanalCourrielAvis::destinataire))
                .map(CanauxCourrielAvisMemoire::copie).toList();
    }

    @Override
    public void enregistrer(CanalCourrielAvis canal) {
        parTenant.computeIfAbsent(canal.locataire(), cle -> new HashMap<>()).put(canal.destinataire(), copie(canal));
    }

    @Override
    public PlafondCourrielsAvis plafond(LocataireId locataire) {
        return plafonds.getOrDefault(locataire, PlafondCourrielsAvis.parDefaut());
    }

    @Override
    public void fixerPlafond(LocataireId locataire, PlafondCourrielsAvis plafond, Acteur auteur, Instant le) {
        plafonds.put(locataire, plafond);
    }

    private static CanalCourrielAvis copie(CanalCourrielAvis canal) {
        return new CanalCourrielAvis(canal.id(), canal.locataire(), canal.destinataire(), canal.etat());
    }
}
