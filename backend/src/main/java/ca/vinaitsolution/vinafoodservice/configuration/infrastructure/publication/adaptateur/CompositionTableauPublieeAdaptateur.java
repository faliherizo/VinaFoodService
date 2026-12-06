package ca.vinaitsolution.vinafoodservice.configuration.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.configuration.application.port.CompositionTableauPubliee;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.entite.TableauDeBord;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.port.TableauDeBordRepository;
import org.springframework.stereotype.Component;

import java.util.List;

/** Composition publiée du tableau de bord, lue par le dépôt du module (composition par défaut sans enregistrement). */
@Component
public class CompositionTableauPublieeAdaptateur implements CompositionTableauPubliee {

    private final TableauDeBordRepository tableaux;

    public CompositionTableauPublieeAdaptateur(TableauDeBordRepository tableaux) {
        this.tableaux = tableaux;
    }

    @Override
    @ReferentielBorne
    public List<String> retenus(LocataireId locataire) {
        return tableaux.charger(locataire).orElseGet(() -> TableauDeBord.parDefaut(locataire)).indicateurs().stream()
                .map(Enum::name).toList();
    }
}
