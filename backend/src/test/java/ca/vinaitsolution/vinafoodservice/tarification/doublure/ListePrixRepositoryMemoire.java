package ca.vinaitsolution.vinafoodservice.tarification.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.entite.ListePrix;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.ListePrixIntrouvable;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.port.ListePrixRepository;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ListePrixId;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Doublure du port d'écriture des listes de prix ; mêmes garanties que l'adaptateur JPA (suite de contrat) : lecture dans le tenant,
 * mise à jour conditionnée à la version lue. La liste est immuable : la doublure la conserve telle quelle.
 */
public final class ListePrixRepositoryMemoire implements ListePrixRepository {

    private final Map<List<Object>, ListePrix> listes = new HashMap<>();

    @Override
    public void ajouter(ListePrix liste) {
        listes.put(cle(liste.entete().locataire(), liste.entete().id()), liste);
    }

    @Override
    public Optional<ListePrix> charger(LocataireId locataire, ListePrixId liste) {
        return Optional.ofNullable(listes.get(cle(locataire, liste)));
    }

    @Override
    public void mettreAJour(ListePrix liste, VersionAgregat versionLue) {
        ListePrix courante = charger(liste.entete().locataire(), liste.entete().id()).orElseThrow(ListePrixIntrouvable::new);
        if (!courante.revision().version().equals(versionLue)) {
            throw courante.revision().concurrente();
        }
        listes.put(cle(liste.entete().locataire(), liste.entete().id()), liste);
    }

    private static List<Object> cle(LocataireId locataire, ListePrixId liste) {
        return List.of(locataire, liste);
    }
}
