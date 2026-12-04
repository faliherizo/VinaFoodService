package ca.vinaitsolution.vinafoodservice.tarification.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.entite.Contrat;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.ContratIntrouvable;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.NumeroContratDejaUtilise;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.port.ContratRepository;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ContratId;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Doublure du port d'écriture des contrats ; mêmes garanties que l'adaptateur JPA (suite de contrat) : numéro unique dans le tenant,
 * lecture dans le tenant, mise à jour conditionnée à la version lue.
 */
public final class ContratRepositoryMemoire implements ContratRepository {

    private final Map<List<Object>, Contrat> contrats = new HashMap<>();

    @Override
    public void ajouter(Contrat contrat) {
        boolean numeroPris = contrats.values().stream().filter(autre -> autre.entete().locataire().equals(contrat.entete().locataire()))
                .anyMatch(autre -> autre.entete().conditions().numero().equals(contrat.entete().conditions().numero()));
        if (numeroPris) {
            throw new NumeroContratDejaUtilise();
        }
        contrats.put(cle(contrat.entete().locataire(), contrat.entete().id()), contrat);
    }

    @Override
    public Optional<Contrat> charger(LocataireId locataire, ContratId contrat) {
        return Optional.ofNullable(contrats.get(cle(locataire, contrat)));
    }

    @Override
    public void mettreAJour(Contrat contrat, VersionAgregat versionLue) {
        Contrat courant = charger(contrat.entete().locataire(), contrat.entete().id()).orElseThrow(ContratIntrouvable::new);
        if (!courant.revision().version().equals(versionLue)) {
            throw courant.revision().concurrente();
        }
        contrats.put(cle(contrat.entete().locataire(), contrat.entete().id()), contrat);
    }

    private static List<Object> cle(LocataireId locataire, ContratId contrat) {
        return List.of(locataire, contrat);
    }
}
