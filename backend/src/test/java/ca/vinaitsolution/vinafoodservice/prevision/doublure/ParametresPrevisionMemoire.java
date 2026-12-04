package ca.vinaitsolution.vinafoodservice.prevision.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.ParametresPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.ParametresPrevisionRepository;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Doublure en mémoire des paramètres de prévision, versionnés (VF-16). */
public final class ParametresPrevisionMemoire implements ParametresPrevisionRepository {

    private final Map<LocataireId, ParametresPrevision> parametres = new HashMap<>();

    @Override
    public Optional<ParametresPrevision> charger(LocataireId locataire) {
        return Optional.ofNullable(parametres.get(locataire)).map(ParametresPrevisionMemoire::copie);
    }

    @Override
    public void enregistrer(ParametresPrevision nouveaux, VersionAgregat versionLue) {
        ParametresPrevision courants = parametres.getOrDefault(nouveaux.locataire(), ParametresPrevision.parDefaut(nouveaux.locataire()));
        if (!courants.revision().version().equals(versionLue)) {
            throw courants.revision().concurrente();
        }
        parametres.put(nouveaux.locataire(), copie(nouveaux));
    }

    private static ParametresPrevision copie(ParametresPrevision source) {
        return new ParametresPrevision(source.locataire(), source.reglage(), source.revision());
    }
}
