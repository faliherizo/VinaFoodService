package ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.ImputerFaitBudgetaireCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.ReprendreImputationsCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.port.ImputationIsolee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.ImputationEnEchec;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.ImputationsEnEchecRepository;

import java.time.Duration;
import java.time.Instant;

/**
 * Passage de la file de reprise d'un tenant (VF-41, ADR 0169) : les imputations dues, au plus {@value #LIMITE}, sont réservées
 * (bail de {@link #BAIL}) puis rejouées chacune dans sa transaction ; une réussite clôt la reprise, un échec reprogramme l'essai
 * selon la cadence et abandonne au dernier. Un échec n'interrompt pas le passage.
 */
public class ReprendreImputationsGestionnaire {

    static final Duration BAIL = Duration.ofMinutes(5);
    static final int LIMITE = 50;

    private final ImputationsEnEchecRepository file;
    private final ImputationIsolee imputation;
    private final Horloge horloge;

    public ReprendreImputationsGestionnaire(ImputationsEnEchecRepository file, ImputationIsolee imputation, Horloge horloge) {
        this.file = file;
        this.imputation = imputation;
        this.horloge = horloge;
    }

    public void traiter(ReprendreImputationsCommande commande) {
        file.reserverDues(commande.locataire(), horloge.maintenant(), BAIL, LIMITE).forEach(this::rejouer);
    }

    private void rejouer(ImputationEnEchec enEchec) {
        try {
            imputation.imputer(new ImputerFaitBudgetaireCommande(enEchec.locataire(), enEchec.fait()));
            enEchec.reussir(horloge.maintenant());
        } catch (RuntimeException echec) {
            Instant maintenant = horloge.maintenant();
            enEchec.echouer(new ImputationEnEchec.Echec(echec.getClass().getSimpleName(), maintenant));
        }
        file.enregistrer(enEchec);
    }
}
