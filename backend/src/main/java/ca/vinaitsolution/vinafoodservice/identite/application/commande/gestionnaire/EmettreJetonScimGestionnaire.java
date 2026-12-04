package ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.EmettreJetonScimCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.port.GenerateurSecretScim;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.JetonScimEmisVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.JetonScim;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.JetonScimRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SecretScim;

/**
 * Émet le jeton SCIM du tenant (ADR 0111) : {@code <tenant>.<secret>}, rendu une seule fois ; seule l'empreinte du secret est
 * conservée et l'ancien jeton cesse d'ouvrir le point SCIM. Journalisé sans le secret (MT-05).
 */
public class EmettreJetonScimGestionnaire {

    static final String SEPARATEUR = ".";

    private final JetonScimRepository jetons;
    private final GenerateurSecretScim generateur;
    private final Horloge horloge;

    public EmettreJetonScimGestionnaire(JetonScimRepository jetons, GenerateurSecretScim generateur, Horloge horloge) {
        this.jetons = jetons;
        this.generateur = generateur;
        this.horloge = horloge;
    }

    @ModificationConfiguration(domaine = "identite.jeton-scim.emettre")
    public JetonScimEmisVue traiter(EmettreJetonScimCommande commande) {
        SecretScim secret = generateur.nouveau();
        JetonScim jeton = JetonScim.emettre(commande.locataire(), secret, horloge.maintenant());
        jetons.remplacer(jeton);
        return new JetonScimEmisVue(commande.locataire().valeur() + SEPARATEUR + secret.valeur(), jeton.emisLe());
    }
}
