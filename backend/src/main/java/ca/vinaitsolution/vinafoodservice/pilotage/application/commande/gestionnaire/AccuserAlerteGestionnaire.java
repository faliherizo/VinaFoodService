package ca.vinaitsolution.vinafoodservice.pilotage.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.AccuserAlerteCommande;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.CalculAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.application.validator.AlertesValidation;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.AlerteIntrouvable;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.AccusesAlertesRepository;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AccuseAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.EtatAlerte;

import java.util.Objects;
import java.util.Optional;

/**
 * Accuse une alerte (EF-47) : vue, ou traitée avec un motif (mise en sourdine motivée), en ajout seul. Seule une alerte que
 * l'utilisateur lit aujourd'hui s'accuse : son site et sa source doivent lui être lisibles.
 */
public class AccuserAlerteGestionnaire {

    public static final String CHAMP_REQUIS = "pilotage.alerte.champ-requis";

    private final CalculAlertes calcul;
    private final AccusesAlertesRepository accuses;
    private final GenerateurIdentifiant identifiants;
    private final Horloge horloge;

    public AccuserAlerteGestionnaire(CalculAlertes calcul, AccusesAlertesRepository accuses, GenerateurIdentifiant identifiants,
                                     Horloge horloge) {
        this.calcul = Objects.requireNonNull(calcul, "calcul");
        this.accuses = Objects.requireNonNull(accuses, "accuses");
        this.identifiants = Objects.requireNonNull(identifiants, "identifiants");
        this.horloge = Objects.requireNonNull(horloge, "horloge");
    }

    /**
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee           sur l'état ou le motif
     * @throws ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.SitePilotageIntrouvable si le site n'est pas lisible
     * @throws AlerteIntrouvable                                                                     si aucune alerte lisible ne
     *                                                                                               porte cette clé aujourd'hui
     */
    public void traiter(AccuserAlerteCommande commande) {
        AccuseAlerte accuse = accuse(commande);
        AccuseAlerte.Cible cible = accuse.cible();
        boolean estLisible = calcul.alertes(commande.locataire(), Optional.of(cible.site())).alertes().stream()
                .anyMatch(vue -> vue.alerte().cle().equals(cible.cle()));
        if (!estLisible) {
            throw new AlerteIntrouvable();
        }
        accuses.ajouter(commande.locataire(), accuse);
    }

    private AccuseAlerte accuse(AccuserAlerteCommande commande) {
        AccuserAlerteCommande.Accuse saisi = commande.accuse();
        ErreursValidation erreurs = new ErreursValidation();
        if (saisi.cle().filter(cle -> !cle.isBlank()).isEmpty()) {
            erreurs.ajouter("cle", CHAMP_REQUIS);
        }
        if (saisi.site().isEmpty()) {
            erreurs.ajouter("siteId", CHAMP_REQUIS);
        }
        Optional<EtatAlerte> etat = erreurs.champ(() -> AlertesValidation.etat(Optional.of(saisi.etat().orElse(""))).orElseThrow());
        erreurs.verifier();
        return new AccuseAlerte(identifiants.nouveau(), new AccuseAlerte.Cible(saisi.cle().orElseThrow(), saisi.site().orElseThrow()),
                etat.orElseThrow(), saisi.motif(), commande.auteur(), horloge.maintenant());
    }
}
