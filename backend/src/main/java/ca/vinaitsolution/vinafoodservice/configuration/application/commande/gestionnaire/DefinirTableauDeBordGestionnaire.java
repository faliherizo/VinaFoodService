package ca.vinaitsolution.vinafoodservice.configuration.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.configuration.application.commande.DefinirTableauDeBordCommande;
import ca.vinaitsolution.vinafoodservice.configuration.application.validator.IndicateursValidation;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.entite.TableauDeBord;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.port.TableauDeBordRepository;

import java.util.ArrayList;
import java.util.List;

/**
 * Compose le tableau de bord par défaut du tenant (MT-06 a, règles 3 et 5) — celui des personnes qu'aucun profil ne concerne
 * (VF-52) : indicateurs connus du code, 1 à 12, sans doublon.
 */
public class DefinirTableauDeBordGestionnaire {

    static final String INDICATEUR_INCONNU = IndicateursValidation.INDICATEUR_INCONNU;
    static final String NOMBRE_INVALIDE = IndicateursValidation.NOMBRE_INVALIDE;
    static final String EN_DOUBLE = IndicateursValidation.EN_DOUBLE;

    private final TableauDeBordRepository tableaux;

    public DefinirTableauDeBordGestionnaire(TableauDeBordRepository tableaux) {
        this.tableaux = tableaux;
    }

    @ModificationConfiguration(domaine = "configuration.tableau-de-bord.definir")
    public void traiter(DefinirTableauDeBordCommande commande) {
        List<ErreurChamp> erreurs = new ArrayList<>();
        tableaux.enregistrer(new TableauDeBord(commande.locataire(), IndicateursValidation.indicateurs(commande.indicateurs(), erreurs)
                .orElseThrow(() -> new ValidationEchouee(erreurs))));
    }
}
