package ca.vinaitsolution.vinafoodservice.configuration.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.entite.TableauDeBord;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.port.TableauDeBordRepository;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Tableaux de bord en mémoire, même contrat que l'adaptateur JPA. */
public final class TableauDeBordMemoire implements TableauDeBordRepository {

    private final Map<LocataireId, TableauDeBord> tableaux = new HashMap<>();

    @Override
    public Optional<TableauDeBord> charger(LocataireId locataire) {
        return Optional.ofNullable(tableaux.get(locataire));
    }

    @Override
    public void enregistrer(TableauDeBord tableau) {
        tableaux.put(tableau.locataire(), tableau);
    }
}
