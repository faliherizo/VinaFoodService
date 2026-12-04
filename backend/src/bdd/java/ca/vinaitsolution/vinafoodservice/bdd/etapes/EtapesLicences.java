package ca.vinaitsolution.vinafoodservice.bdd.etapes;

import ca.vinaitsolution.vinafoodservice.bdd.socle.Monde;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.ReleverLicencesCommande;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire.ReleverLicencesGestionnaire;
import io.cucumber.java.fr.Étantdonné;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Relevé quotidien des licences (ENF-16, ADR 0114) pris pour le tenant du scénario, comme le fait la tâche planifiée : une
 * transaction par tenant. Aucune route ne déclenche un relevé : c'est la seule préparation qui ne passe pas par l'API.
 */
public class EtapesLicences {

    private final Monde monde;
    private final ReleverLicencesGestionnaire releve;
    private final TransactionTemplate transaction;

    public EtapesLicences(Monde monde, ReleverLicencesGestionnaire releve, PlatformTransactionManager transactions) {
        this.monde = monde;
        this.releve = releve;
        this.transaction = new TransactionTemplate(transactions);
    }

    @Étantdonné("le relevé quotidien des licences du tenant est pris")
    public void releverLeTenant() {
        transaction.executeWithoutResult(etat -> releve.traiter(new ReleverLicencesCommande(new LocataireId(monde.locataire()))));
    }
}
