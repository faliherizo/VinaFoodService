package ca.vinaitsolution.vinafoodservice.bdd.etapes;

import ca.vinaitsolution.vinafoodservice.bdd.socle.ContexteBdd;
import ca.vinaitsolution.vinafoodservice.bdd.socle.Monde;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.EmettreAvisAlertesCommande;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.gestionnaire.EmettreAvisAlertesGestionnaire;
import ca.vinaitsolution.vinafoodservice.retention.application.commande.PurgerCommande;
import ca.vinaitsolution.vinafoodservice.retention.application.commande.gestionnaire.PurgerGestionnaire;
import io.cucumber.java.fr.Quand;
import io.cucumber.java.fr.Étantdonné;
import org.springframework.transaction.support.TransactionTemplate;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Passage des avis d'alertes (VF-50, ADR 0178) et purge de conservation (VF-56, ADR 0184). Jeu : {@code avis-alertes.json}. Aucune
 * route n'émet ni ne purge les avis : les tâches planifiées, coupées en essai, appellent leur gestionnaire pour chaque tenant actif ;
 * les étapes l'appellent pour le tenant du scénario, comme le prévoit le principe 6 du README. L'âge d'un avis n'est publié par aucune
 * route : l'étape qui le vieillit recule sa date d'émission par la connexion du propriétaire.
 */
public class EtapesAvisAlertes {

    private final Monde monde;
    private final EmettreAvisAlertesGestionnaire emission;
    private final PurgerGestionnaire purge;
    private final TransactionTemplate transaction;

    public EtapesAvisAlertes(Monde monde, EmettreAvisAlertesGestionnaire emission, PurgerGestionnaire purge, TransactionTemplate transaction) {
        this.monde = monde;
        this.emission = emission;
        this.purge = purge;
        this.transaction = transaction;
    }

    @Quand("le passage des avis d'alertes a lieu")
    public void passage() {
        emission.traiter(new EmettreAvisAlertesCommande(new LocataireId(monde.locataire())));
    }

    @Étantdonné("les avis d'alertes du tenant ont été émis il y a {texte} jours")
    public void vieillir(String jours) {
        int vieillis = ContexteBdd.base().sql("UPDATE pilotage.avis_alerte SET emis_le = emis_le - make_interval(days => :j) "
                + "WHERE locataire_id = :t").param("j", Integer.parseInt(jours)).param("t", monde.locataire()).update();
        assertThat(vieillis).as("avis d'alertes du tenant à vieillir").isPositive();
    }

    @Quand("le passage de la purge de conservation a lieu")
    public void purger() {
        transaction.executeWithoutResult(etat -> purge.traiter(new PurgerCommande(new LocataireId(monde.locataire()))));
    }
}
