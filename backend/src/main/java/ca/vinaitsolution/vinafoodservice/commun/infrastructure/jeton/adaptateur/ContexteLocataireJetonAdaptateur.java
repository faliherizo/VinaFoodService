package ca.vinaitsolution.vinafoodservice.commun.infrastructure.jeton.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.AccesInterdit;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.jeton.AuthentificationCourante;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.jeton.RevendicationsJeton;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Le tenant vient de la revendication du jeton, déjà contrôlée par {@code ValidateurLocataire} à la validation : un UUID, ou rien
 * pour un jeton de la plateforme (ADR 0011). Sans tenant, la lecture est refusée (403, comme toute route de tenant), jamais une
 * erreur interne : les routes de session le refusent en amont ({@code SessionDuTenant}), ce refus garde toute autre route (VF-84).
 */
@Component
public class ContexteLocataireJetonAdaptateur implements ContexteLocataire {

    @Override
    public LocataireId locataireId() {
        String locataire = AuthentificationCourante.jeton().getClaimAsString(RevendicationsJeton.LOCATAIRE);
        if (locataire == null) {
            throw new AccesInterdit(ContexteLocataire.SANS_TENANT);
        }
        return new LocataireId(UUID.fromString(locataire));
    }
}
