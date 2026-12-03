package ca.vinaitsolution.vinafoodservice.identite.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CourrielCompte;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.EmpreinteMotDePasse;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.EtatCompteLocal;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;

import java.time.Duration;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Compte local d'un utilisateur (EF-30, EF-32, ADR 0039). Invariants : sans mot de passe défini, ou pendant son délai d'attente, il
 * n'authentifie personne. Au-delà des échecs tolérés par le tenant, chaque échec impose un délai progressif (1 s, 2 s, 4 s…) borné par
 * le délai maximal du tenant : un tiers qui échoue sans fin ne peut retarder la personne que de ce délai borné, jamais la bloquer.
 * Une connexion réussie ou un mot de passe redéfini (libre-service) remet le délai à zéro ; redéfinir le mot de passe, ou se
 * déconnecter, incrémente la génération, ce qui ferme toutes les sessions ouvertes.
 */
public final class CompteLocal {

    static final Duration DELAI_INITIAL = Duration.ofSeconds(1);
    /** Au-delà, 2^rang secondes dépasse tout délai maximal admis (24 h) : inutile de calculer. */
    static final int RANG_PLAFOND = 17;

    private final LocataireId locataire;
    private final UtilisateurId utilisateur;
    private CourrielCompte courriel;
    private EtatCompteLocal etat;

    public CompteLocal(LocataireId locataire, UtilisateurId utilisateur, CourrielCompte courriel, EtatCompteLocal etat) {
        this.locataire = Objects.requireNonNull(locataire, "locataire");
        this.utilisateur = Objects.requireNonNull(utilisateur, "utilisateur");
        this.courriel = Objects.requireNonNull(courriel, "courriel");
        this.etat = Objects.requireNonNull(etat, "etat");
    }

    /** Compte ouvert par l'administrateur des accès : la personne définira son mot de passe par le lien reçu. */
    public static CompteLocal ouvrir(Utilisateur utilisateur, CourrielCompte courriel) {
        return new CompteLocal(utilisateur.locataire(), utilisateur.id(), courriel, EtatCompteLocal.initial());
    }

    public void changerCourriel(CourrielCompte nouveau) {
        courriel = Objects.requireNonNull(nouveau, "nouveau");
    }

    public boolean estEnAttente(Instant maintenant) {
        return etat.essaiPermisLe().filter(maintenant::isBefore).isPresent();
    }

    /** Un mot de passe est défini et le délai d'attente est écoulé. */
    public boolean peutSAuthentifier(Instant maintenant) {
        return etat.empreinte().isPresent() && !estEnAttente(maintenant);
    }

    /** Échec de vérification : au-delà des échecs tolérés, le prochain essai n'est permis qu'après un délai qui double, borné. */
    public void enregistrerEchec(Instant maintenant, ParametresConnexionLocale parametres) {
        int echecs = etat.echecs() + 1;
        Optional<Instant> essaiPermisLe = echecs < parametres.essaisMaximum() ? Optional.empty()
                : Optional.of(maintenant.plus(delai(echecs - parametres.essaisMaximum(), parametres.verrouillage())));
        etat = new EtatCompteLocal(etat.empreinte(), etat.generation(), echecs, essaiPermisLe);
    }

    /** Ferme toutes les sessions ouvertes (déconnexion) sans toucher au mot de passe. */
    public void revoquerSessions() {
        etat = new EtatCompteLocal(etat.empreinte(), etat.generation() + 1, etat.echecs(), etat.essaiPermisLe());
    }

    /** 1 s pour le premier échec au-delà du seuil, puis le double à chaque échec, sans dépasser le délai maximal. */
    public static Duration delai(int rang, Duration maximal) {
        return rang >= RANG_PLAFOND ? maximal : Collections.min(List.of(DELAI_INITIAL.multipliedBy(1L << rang), maximal));
    }

    public void enregistrerSucces() {
        etat = new EtatCompteLocal(etat.empreinte(), etat.generation(), 0, Optional.empty());
    }

    public void definirMotDePasse(EmpreinteMotDePasse empreinte) {
        etat = new EtatCompteLocal(Optional.of(empreinte), etat.generation() + 1, 0, Optional.empty());
    }

    public LocataireId locataire() {
        return locataire;
    }

    public UtilisateurId utilisateur() {
        return utilisateur;
    }

    public CourrielCompte courriel() {
        return courriel;
    }

    public EtatCompteLocal etat() {
        return etat;
    }
}
