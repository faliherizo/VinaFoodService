package ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.RegistreLocataires;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.VerifierJetonScimRequete;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.JetonScim;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.JetonScimRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.EmpreinteJetonScim;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SecretScim;

import java.util.Optional;
import java.util.UUID;

/**
 * Tenant authentifié par un jeton SCIM (ADR 0111) : le préfixe désigne le tenant, qui doit être inscrit et actif ; l'empreinte du
 * secret est cherchée dans ce tenant seulement et comparée en temps constant. Tout échec rend vide, sans dire pourquoi. Un secret
 * bien formé est toujours condensé, même sans jeton à lui comparer : la durée ne distingue pas un tenant sans jeton d'un mauvais
 * secret (la lecture du jeton, elle, reste propre au tenant actif).
 */
public class VerifierJetonScimGestionnaire {

    static final char SEPARATEUR = '.';
    /** Empreinte d'aucun jeton émis : comparée quand le tenant n'en a pas, pour un travail égal. */
    private static final EmpreinteJetonScim FACTICE = EmpreinteJetonScim.de(new SecretScim("0".repeat(43)));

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
        if (secret.isEmpty()) {
            return Optional.empty();
        }
        Optional<JetonScim> jeton = locataire(porteur.substring(0, separateur)).filter(registre::estActif).flatMap(jetons::charger);
        boolean authentifie = jeton.map(trouve -> trouve.authentifie(secret.get())).orElseGet(() -> comparerSansJeton(secret.get()));
        return jeton.filter(trouve -> authentifie).map(JetonScim::locataire);
    }

    /** Toujours faux : le secret n'est comparé qu'à une empreinte factice, pour la seule durée. */
    private static boolean comparerSansJeton(SecretScim secret) {
        FACTICE.correspond(secret);
        return false;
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
