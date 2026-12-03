package ca.vinaitsolution.vinafoodservice.commun.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.EvenementDomaine;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

/** Publication synchrone dans le processus : les écouteurs s'exécutent avant le retour, leurs erreurs remontent. */
@Component
public class PublicateurEvenementsSpringAdaptateur implements PublicateurEvenements {

    private final ApplicationEventPublisher publicateur;

    public PublicateurEvenementsSpringAdaptateur(ApplicationEventPublisher publicateur) {
        this.publicateur = publicateur;
    }

    @Override
    public void publier(EvenementDomaine evenement) {
        publicateur.publishEvent(evenement);
    }
}
