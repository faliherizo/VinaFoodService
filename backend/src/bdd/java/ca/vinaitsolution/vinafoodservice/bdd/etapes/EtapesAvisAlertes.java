package ca.vinaitsolution.vinafoodservice.bdd.etapes;

import ca.vinaitsolution.vinafoodservice.bdd.socle.Monde;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.EmettreAvisAlertesCommande;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.gestionnaire.EmettreAvisAlertesGestionnaire;
import io.cucumber.java.fr.Quand;

/**
 * Passage des avis d'alertes (VF-50, ADR 0178). Jeu : {@code avis-alertes.json}. Aucune route n'émet les avis : la tâche planifiée,
 * coupée en essai, appelle le gestionnaire pour chaque tenant actif ; l'étape l'appelle pour le tenant du scénario, comme le prévoit
 * le principe 6 du README.
 */
public class EtapesAvisAlertes {

    private final Monde monde;
    private final EmettreAvisAlertesGestionnaire emission;

    public EtapesAvisAlertes(Monde monde, EmettreAvisAlertesGestionnaire emission) {
        this.monde = monde;
        this.emission = emission;
    }

    @Quand("le passage des avis d'alertes a lieu")
    public void passage() {
        emission.traiter(new EmettreAvisAlertesCommande(new LocataireId(monde.locataire())));
    }
}
