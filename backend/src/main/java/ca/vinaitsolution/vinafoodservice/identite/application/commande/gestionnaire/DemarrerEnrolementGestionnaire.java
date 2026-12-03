package ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.identite.application.commande.ReauthentifierCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.DemarrerEnrolementCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.port.ChiffrementSecondFacteur;
import ca.vinaitsolution.vinafoodservice.identite.application.port.GenerateurCodeQr;
import ca.vinaitsolution.vinafoodservice.identite.application.port.GenerateurSecondFacteur;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.EnrolementVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.SecondFacteur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.SecondFacteurDejaActif;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.UtilisateurIntrouvable;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.SecondFacteurRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.UtilisateurRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SecretTotp;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Enrôlement du second facteur depuis une session ouverte, depuis le réseau de l'établissement et après ressaisie du mot de passe
 * ({@link ReauthentifierGestionnaire}, ASVS V3.7.1, ADR 0045) : secret neuf de 160 bits, chiffré, en attente du premier code
 * (un enrôlement inachevé est remplacé). Rendu une seule fois : clé lisible (WCAG 1.1.1 : jamais le QR seul), URL {@code otpauth}
 * compacte — algorithme, chiffres et période par défaut omis, pour que le QR reste petit — et sa matrice QR.
 */
public class DemarrerEnrolementGestionnaire {

    static final String EMETTEUR = "VinaFoodService";
    /** Au-delà, le QR dépasserait la version 10 : le libellé se réduit à l'émetteur (le sujet n'y est qu'un repère). */
    static final int LONGUEUR_MAXIMALE_URI = 200;

    private final UtilisateurRepository utilisateurs;
    private final SecondFacteurRepository facteurs;
    private final Services services;

    /** Aléatoire, chiffrement, code QR et ré-authentification. */
    public record Services(GenerateurSecondFacteur generateur, ChiffrementSecondFacteur chiffrement, GenerateurCodeQr qr,
                           ReauthentifierGestionnaire reauthentification) {
    }

    public DemarrerEnrolementGestionnaire(UtilisateurRepository utilisateurs, SecondFacteurRepository facteurs, Services services) {
        this.utilisateurs = utilisateurs;
        this.facteurs = facteurs;
        this.services = services;
    }

    public EnrolementVue traiter(DemarrerEnrolementCommande commande) {
        services.reauthentification().traiter(new ReauthentifierCommande(commande.locataire(), commande.sujet(), commande.preuve()));
        Utilisateur utilisateur = utilisateurs.parSujet(commande.locataire(), commande.sujet()).filter(Utilisateur::estActif)
                .orElseThrow(UtilisateurIntrouvable::new);
        if (facteurs.charger(commande.locataire(), utilisateur.id()).filter(facteur -> facteur.etat().estActif()).isPresent()) {
            throw new SecondFacteurDejaActif();
        }
        SecretTotp secret = services.generateur().secret();
        facteurs.enregistrer(SecondFacteur.enAttente(commande.locataire(), utilisateur.id(),
                services.chiffrement().chiffrer(commande.locataire(), utilisateur.id(), secret)));
        String uri = uri(commande.sujet().valeur(), secret);
        return new EnrolementVue(secret.cleLisible(), uri, services.qr().matrice(uri));
    }

    /**
     * {@code otpauth://totp/VinaFoodService:<sujet>?secret=<Base32>&issuer=VinaFoodService} (format de Google Authenticator) ; pour un sujet très
     * long, {@code otpauth://totp/VinaFoodService?secret=…}.
     */
    static String uri(String sujet, SecretTotp secret) {
        String parametres = "?secret=" + secret.base32() + "&issuer=" + EMETTEUR;
        String complete = "otpauth://totp/" + URLEncoder.encode(EMETTEUR + ":" + sujet, StandardCharsets.UTF_8).replace("+", "%20")
                + parametres;
        return complete.length() <= LONGUEUR_MAXIMALE_URI ? complete : "otpauth://totp/" + EMETTEUR + parametres;
    }
}
