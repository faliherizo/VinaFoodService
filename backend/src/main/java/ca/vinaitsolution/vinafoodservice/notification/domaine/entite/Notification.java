package ca.vinaitsolution.vinafoodservice.notification.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.AdresseCourriel;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.LangueCourriel;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.NotificationId;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.ReferenceAvis;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.StatutNotification;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.TypeNotification;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Notification de la boîte d'envoi (MT-08 a, règles 2 et 4) : type et destinataire seulement, jamais une donnée de l'événement.
 * Au plus {@value #TENTATIVES_MAXIMALES} tentatives ; un canal non configuré la met en échec sans attendre. Une langue choisie par
 * le destinataire (VF-59) rend le courriel unilingue. Elle peut garder l'identifiant de l'objet qu'elle annonce (VF-92), jamais son
 * contenu.
 */
public final class Notification {

    public static final int TENTATIVES_MAXIMALES = 3;

    private final Identite identite;
    private final Optional<LangueCourriel> langue;
    private final Optional<ReferenceAvis> reference;
    private Suivi suivi;

    /** Identifiant, tenant, type, destinataire et moment de la préparation. */
    public record Identite(NotificationId id, LocataireId locataire, TypeNotification type, AdresseCourriel destinataire, Instant preparee) {

        public Identite {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(locataire, "locataire");
            Objects.requireNonNull(type, "type");
            Objects.requireNonNull(destinataire, "destinataire");
            Objects.requireNonNull(preparee, "preparee");
        }
    }

    /** Statut, tentatives, dernier motif d'échec et moment du dernier traitement. */
    public record Suivi(StatutNotification statut, int tentatives, Optional<String> motif, Optional<Instant> traitee) {

        public static final Suivi INITIAL = new Suivi(StatutNotification.EN_ATTENTE, 0, Optional.empty(), Optional.empty());

        public Suivi {
            Objects.requireNonNull(statut, "statut");
            Objects.requireNonNull(motif, "motif");
            Objects.requireNonNull(traitee, "traitee");
        }
    }

    public Notification(Identite identite, Suivi suivi) {
        this(identite, suivi, Optional.empty());
    }

    public Notification(Identite identite, Suivi suivi, Optional<LangueCourriel> langue) {
        this(identite, suivi, langue, Optional.empty());
    }

    /** Notification qui garde la référence de l'objet qu'elle annonce (une commande, VF-92) pour en signaler l'échec. */
    public Notification(Identite identite, Suivi suivi, Optional<LangueCourriel> langue, Optional<ReferenceAvis> reference) {
        this.identite = Objects.requireNonNull(identite, "identite");
        this.suivi = Objects.requireNonNull(suivi, "suivi");
        this.langue = Objects.requireNonNull(langue, "langue");
        this.reference = Objects.requireNonNull(reference, "reference");
    }

    public static Notification preparer(Identite identite) {
        return new Notification(identite, Suivi.INITIAL);
    }

    /** Notification rédigée dans la seule langue choisie par son destinataire. */
    public static Notification preparer(Identite identite, LangueCourriel langue) {
        return new Notification(identite, Suivi.INITIAL, Optional.of(langue));
    }

    public void envoyee(Instant le) {
        suivi = new Suivi(StatutNotification.ENVOYEE, suivi.tentatives() + 1, Optional.empty(), Optional.of(le));
    }

    /** Échec passager : la notification reste en attente jusqu'à la dernière tentative permise. */
    public void echouee(String motif, Instant le) {
        int tentatives = suivi.tentatives() + 1;
        StatutNotification statut = tentatives >= TENTATIVES_MAXIMALES ? StatutNotification.ECHEC : StatutNotification.EN_ATTENTE;
        suivi = new Suivi(statut, tentatives, Optional.of(motif), Optional.of(le));
    }

    /** Échec sans nouvelle tentative possible (canal non configuré). */
    public void abandonnee(String motif, Instant le) {
        suivi = new Suivi(StatutNotification.ECHEC, suivi.tentatives() + 1, Optional.of(motif), Optional.of(le));
    }

    public NotificationId id() {
        return identite.id();
    }

    public Identite identite() {
        return identite;
    }

    public Suivi suivi() {
        return suivi;
    }

    public Optional<LangueCourriel> langue() {
        return langue;
    }

    /** Objet annoncé (identifiant seul, jamais son contenu) ; vide pour un avis sans objet suivi. */
    public Optional<ReferenceAvis> reference() {
        return reference;
    }

    /** La même notification, référencée à l'objet qu'elle annonce. */
    public Notification referencee(Optional<ReferenceAvis> objet) {
        return new Notification(identite, suivi, langue, objet);
    }

    /** Vrai si la notification a échoué sans nouvelle tentative possible. */
    public boolean estEnEchec() {
        return suivi.statut() == StatutNotification.ECHEC;
    }
}
