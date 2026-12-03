package ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.ReauthentifierCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.ConfirmerEnrolementCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.port.CalculTotp;
import ca.vinaitsolution.vinafoodservice.identite.application.port.ChiffrementSecondFacteur;
import ca.vinaitsolution.vinafoodservice.identite.application.port.GenerateurSecondFacteur;
import ca.vinaitsolution.vinafoodservice.identite.application.port.JournalAcces;
import ca.vinaitsolution.vinafoodservice.identite.application.port.UniteDeTravail;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.CodesSecoursVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.SecondFacteur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.CodeEnrolementInvalide;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.EnrolementIntrouvable;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.SecondFacteurDejaActif;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.UtilisateurIntrouvable;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.SecondFacteurRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.UtilisateurRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CodeVerification;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.EvenementAcces;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SecretTotp;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Premier code de l'application d'authentification (ADR 0045), depuis le réseau de l'établissement et après ressaisie du mot de passe
 * ({@link ReauthentifierGestionnaire}) : juste, le second facteur devient actif (ce pas ne resservira pas) et
 * {@value #CODES_SECOURS} codes de secours à usage unique sont émis — rendus une seule fois, conservés par leur empreinte. Faux, il
 * reste en attente. Un code de secours n'est pas admis ici : seule l'application prouve l'enrôlement.
 */
public class ConfirmerEnrolementGestionnaire {

    static final int CODES_SECOURS = 10;
    private static final int GROUPE = 4;

    private final UtilisateurRepository utilisateurs;
    private final SecondFacteurRepository facteurs;
    private final Services services;

    /** Aléatoire et empreintes, déchiffrement, calcul TOTP, ré-authentification, journal, unité de travail, horloge. */
    public record Services(GenerateurSecondFacteur generateur, ChiffrementSecondFacteur chiffrement, CalculTotp totp,
                           ReauthentifierGestionnaire reauthentification, JournalAcces journal, UniteDeTravail unite, Horloge horloge) {
    }

    public ConfirmerEnrolementGestionnaire(UtilisateurRepository utilisateurs, SecondFacteurRepository facteurs, Services services) {
        this.utilisateurs = utilisateurs;
        this.facteurs = facteurs;
        this.services = services;
    }

    public CodesSecoursVue traiter(ConfirmerEnrolementCommande commande) {
        if (!commande.code().estTotp()) {
            throw ValidationEchouee.surLeChamp(CodeVerification.CHAMP, CodeVerification.FORMAT);
        }
        services.reauthentification().traiter(new ReauthentifierCommande(commande.locataire(), commande.sujet(), commande.preuve()));
        Utilisateur utilisateur = utilisateurs.parSujet(commande.locataire(), commande.sujet()).filter(Utilisateur::estActif)
                .orElseThrow(UtilisateurIntrouvable::new);
        List<String> codes = services.unite().executer(() -> activer(utilisateur, commande.code()));
        services.journal().consigner(new EvenementAcces(commande.locataire(), EvenementAcces.Nature.SECOND_FACTEUR_ENROLE,
                Optional.of(commande.sujet()), Optional.empty(), Optional.empty(), ""));
        return new CodesSecoursVue(codes.stream().map(ConfirmerEnrolementGestionnaire::lisible).toList());
    }

    private List<String> activer(Utilisateur utilisateur, CodeVerification code) {
        SecondFacteur facteur = facteurs.chargerPourModification(utilisateur.locataire(), utilisateur.id())
                .orElseThrow(EnrolementIntrouvable::new);
        if (facteur.etat().estActif()) {
            throw new SecondFacteurDejaActif();
        }
        Instant maintenant = services.horloge().maintenant();
        SecretTotp secret = services.chiffrement().dechiffrer(facteur.locataire(), facteur.utilisateur(), facteur.secret());
        if (!facteur.activer(code.reveler(), maintenant, pas -> services.totp().code(secret, pas))) {
            throw new CodeEnrolementInvalide();
        }
        facteurs.enregistrer(facteur);
        List<String> codes = services.generateur().codesSecours(CODES_SECOURS);
        facteurs.remplacerCodesSecours(facteur.locataire(), facteur.utilisateur(),
                codes.stream().map(services.generateur()::empreinte).collect(Collectors.toSet()));
        return codes;
    }

    /** Code de secours en groupes de quatre, séparés par des tirets (ignorés à la saisie). */
    static String lisible(String code) {
        StringBuilder groupe = new StringBuilder();
        for (int rang = 0; rang < code.length(); rang += GROUPE) {
            groupe.append(rang == 0 ? "" : "-").append(code, rang, Math.min(rang + GROUPE, code.length()));
        }
        return groupe.toString();
    }
}
