package ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.RegistreLocataires;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.VerifierJetonScimRequete;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.JetonScim;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.JetonScimRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SecretScim;

import java.util.Optional;
import java.util.UUID;

/**
 * Tenant authentifié par un jeton SCIM (ADR 0111) : le préfixe désigne le tenant, qui doit être inscrit et actif ; l'empreinte du
 * secret est cherchée dans ce tenant seulement et comparée en temps constant. Tout échec rend vide, sans dire pourquoi.
 */
public class VerifierJetonScimGestionnaire {

    static final char SEPARATEUR = '.';

    private final JetonScimRepository jetons;
    private final RegistreLocataires registre;

    public VerifierJetonScimGestionnaire(JetonScimRepository jetons, RegistreLocataires registre) {
        this.jetons = jetons;
        this.registre = registre;
    }

    public Optional<LocataireId> traiter(VerifierJetonScimRequete requete) {
        String porteur = requete.porteur() == null ? "" : requete.porteur();
        int separateur = porteur.indexOf(SEPARATEUR);
        if (separateur < 0) {
            return Optional.empty();
        }
        Optional<SecretScim> secret = SecretScim.lire(porteur.substring(separateur + 1));
        return locataire(porteur.substring(0, separateur)).filter(registre::estActif)
                .filter(locataire -> secret.isPresent())
                .flatMap(jetons::charger).filter(jeton -> jeton.authentifie(secret.orElseThrow())).map(JetonScim::locataire);
    }

    private static Optional<LocataireId> locataire(String prefixe) {
        try {
            UUID lu = UUID.fromString(prefixe);
            return lu.toString().equals(prefixe) ? Optional.of(new LocataireId(lu)) : Optional.empty();
        } catch (IllegalArgumentException malForme) {
            return Optional.empty();
        }
    }
}
