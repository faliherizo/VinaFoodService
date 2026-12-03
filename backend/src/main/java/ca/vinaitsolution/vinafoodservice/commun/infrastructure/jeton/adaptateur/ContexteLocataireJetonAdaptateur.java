package ca.vinaitsolution.vinafoodservice.commun.infrastructure.jeton.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.jeton.AuthentificationCourante;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.jeton.RevendicationsJeton;
import org.springframework.stereotype.Component;

import java.util.UUID;

/** Le tenant vient de la revendication du jeton, déjà contrôlée par {@code ValidateurLocataire} à la validation. */
@Component
public class ContexteLocataireJetonAdaptateur implements ContexteLocataire {

    @Override
    public LocataireId locataireId() {
        String locataire = AuthentificationCourante.jeton().getClaimAsString(RevendicationsJeton.LOCATAIRE);
        return new LocataireId(UUID.fromString(locataire));
    }
}
