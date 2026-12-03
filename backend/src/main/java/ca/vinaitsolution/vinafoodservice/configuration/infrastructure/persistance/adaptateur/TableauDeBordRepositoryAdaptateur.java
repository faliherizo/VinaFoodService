package ca.vinaitsolution.vinafoodservice.configuration.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.entite.TableauDeBord;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.port.TableauDeBordRepository;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.IndicateurTableau;
import ca.vinaitsolution.vinafoodservice.configuration.infrastructure.persistance.depot.TableauDeBordDepot;
import ca.vinaitsolution.vinafoodservice.configuration.infrastructure.persistance.jpa.TableauDeBordJpa;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Optional;

/**
 * Tableau de bord sur Spring Data JPA (ADR 0009) : ligne créée sans conflit puis remplacée. Un nom d'indicateur retiré du code est
 * ignoré à la lecture (le tableau reste affichable).
 */
@Repository
public class TableauDeBordRepositoryAdaptateur implements TableauDeBordRepository {

    private static final TypeReference<List<String>> NOMS = new TypeReference<>() {
    };

    private final TableauDeBordDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;
    private final JsonMapper json;

    public TableauDeBordRepositoryAdaptateur(TableauDeBordDepot depot, EntityManager entites, PorteeLocataire portee, JsonMapper json) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
        this.json = json;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<TableauDeBord> charger(LocataireId locataire) {
        portee.appliquer(locataire);
        return depot.findById(locataire.valeur()).map(jpa -> json.readValue(jpa.indicateurs(), NOMS).stream()
                .flatMap(nom -> IndicateurTableau.parNom(nom).stream()).toList())
                .filter(TableauDeBord::estValide).map(indicateurs -> new TableauDeBord(locataire, indicateurs));
    }

    @Override
    @Transactional
    public void enregistrer(TableauDeBord tableau) {
        portee.appliquer(tableau.locataire());
        depot.initialiser(tableau.locataire().valeur());
        entites.merge(new TableauDeBordJpa(tableau.locataire().valeur(),
                json.writeValueAsString(tableau.indicateurs().stream().map(Enum::name).toList())));
    }
}
