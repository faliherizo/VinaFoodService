package ca.vinaitsolution.vinafoodservice.inventaire.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.ParametresInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.ParametresInventaireRepository;

import java.util.HashMap;
import java.util.Map;

/** Paramètres en mémoire, avec la même mise à jour conditionnelle à la version lue que l'adaptateur. */
public class ParametresInventaireRepositoryMemoire implements ParametresInventaireRepository {

    private final Map<LocataireId, ParametresInventaire> parametres = new HashMap<>();

    @Override
    public synchronized ParametresInventaire charger(LocataireId locataire) {
        return parametres.getOrDefault(locataire, ParametresInventaire.parDefaut(locataire));
    }

    @Override
    public synchronized void enregistrer(ParametresInventaire nouveaux, VersionAgregat versionLue) {
        ParametresInventaire courants = charger(nouveaux.locataire());
        if (!courants.revision().version().equals(versionLue)) {
            throw courants.revision().concurrente();
        }
        parametres.put(nouveaux.locataire(), nouveaux);
    }
}
