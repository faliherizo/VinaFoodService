package ca.vinaitsolution.vinafoodservice.configuration.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.configuration.application.commande.DefinirTableauDeBordCommande;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.entite.TableauDeBord;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.port.TableauDeBordRepository;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.IndicateurTableau;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;

/** Compose le tableau de bord du tenant (MT-06 a, règles 3 et 5) : indicateurs connus du code, 1 à 12, sans doublon. */
public class DefinirTableauDeBordGestionnaire {

    static final String INDICATEUR_INCONNU = "configuration.tableau.indicateur-inconnu";
    static final String NOMBRE_INVALIDE = "configuration.tableau.nombre-invalide";
    static final String EN_DOUBLE = "configuration.tableau.indicateur-en-double";

    private final TableauDeBordRepository tableaux;

    public DefinirTableauDeBordGestionnaire(TableauDeBordRepository tableaux) {
        this.tableaux = tableaux;
    }

    @ModificationConfiguration(domaine = "configuration.tableau-de-bord.definir")
    public void traiter(DefinirTableauDeBordCommande commande) {
        List<Optional<IndicateurTableau>> lus = commande.indicateurs().stream().map(IndicateurTableau::parNom).toList();
        if (lus.stream().anyMatch(Optional::isEmpty)) {
            throw ValidationEchouee.surLeChamp("indicateurs", INDICATEUR_INCONNU);
        }
        List<IndicateurTableau> indicateurs = lus.stream().map(Optional::orElseThrow).toList();
        if (indicateurs.isEmpty() || indicateurs.size() > TableauDeBord.MAXIMUM) {
            throw ValidationEchouee.surLeChamp("indicateurs", NOMBRE_INVALIDE);
        }
        if (new HashSet<>(indicateurs).size() != indicateurs.size()) {
            throw ValidationEchouee.surLeChamp("indicateurs", EN_DOUBLE);
        }
        tableaux.enregistrer(new TableauDeBord(commande.locataire(), indicateurs));
    }
}
