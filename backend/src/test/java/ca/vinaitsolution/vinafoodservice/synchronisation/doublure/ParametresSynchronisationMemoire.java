package ca.vinaitsolution.vinafoodservice.synchronisation.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.entite.ParametresSynchronisation;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.port.ParametresSynchronisationRepository;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.DureeHorsLigne;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Paramètres de la synchronisation en mémoire, écrits sur la version lue comme en base (ADR 0040). */
public final class ParametresSynchronisationMemoire implements ParametresSynchronisationRepository {

    private record Ligne(DureeHorsLigne duree, Revision revision) {
    }

    private final Map<LocataireId, Ligne> lignes = new HashMap<>();

    @Override
    public Optional<ParametresSynchronisation> charger(LocataireId locataire) {
        return Optional.ofNullable(lignes.get(locataire)).map(ligne -> new ParametresSynchronisation(locataire, ligne.duree(),
                ligne.revision()));
    }

    @Override
    public void enregistrer(ParametresSynchronisation parametres, VersionAgregat versionLue) {
        VersionAgregat courante = Optional.ofNullable(lignes.get(parametres.locataire())).map(ligne -> ligne.revision().version())
                .orElse(VersionAgregat.INITIALE);
        if (!courante.equals(versionLue)) {
            throw charger(parametres.locataire()).orElseThrow().revision().concurrente();
        }
        lignes.put(parametres.locataire(), new Ligne(parametres.duree(), parametres.revision()));
    }
}
