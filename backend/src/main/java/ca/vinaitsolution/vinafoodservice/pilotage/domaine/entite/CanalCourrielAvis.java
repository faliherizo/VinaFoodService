package ca.vinaitsolution.vinafoodservice.pilotage.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.LangueAvis;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.PlafondCourrielsAvis;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Canal courriel des avis d'alertes d'une personne (VF-59, ADR 0186) : les avis restent toujours dans l'application ; un résumé par
 * courriel n'est envoyé qu'avec un consentement explicite (finalité {@value #FINALITE}), révocable à tout moment (Loi 25). Le retrait
 * efface le consentement et garde sa date, preuve du retrait. Au plus un plafond de courriels par période glissante de 24 heures,
 * ouverte par le premier envoi.
 */
public final class CanalCourrielAvis {

    /** Code de la finalité consentie : résumé des avis d'alertes nouveaux, lien vers « Mes avis ». */
    public static final String FINALITE = "pilotage.avis-alertes.courriel.v1";
    public static final Duration FENETRE = Duration.ofHours(24);

    private final UUID id;
    private final LocataireId locataire;
    private final String destinataire;
    private Etat etat;

    /** Consentement donné : instant, langue choisie et finalité consentie. */
    public record Consentement(Instant le, LangueAvis langue, String finalite) {

        public Consentement {
            Objects.requireNonNull(le, "le");
            Objects.requireNonNull(langue, "langue");
            Objects.requireNonNull(finalite, "finalite");
        }
    }

    /** Envois de la période ouverte au premier d'entre eux (aucune période avant le premier envoi). */
    public record Envois(Optional<Instant> debut, int nombre) {

        public static final Envois AUCUN = new Envois(Optional.empty(), 0);

        public Envois {
            Objects.requireNonNull(debut, "debut");
            if (nombre < 0) {
                throw new IllegalArgumentException("nombre d'envois négatif");
            }
        }

        boolean estEchue(Instant le) {
            return debut.map(ouverte -> !le.isBefore(ouverte.plus(FENETRE))).orElse(true);
        }
    }

    /** Consentement en cours (vide : aucun), date du dernier retrait, envois de la période. */
    public record Etat(Optional<Consentement> consentement, Optional<Instant> retireLe, Envois envois) {

        public Etat {
            Objects.requireNonNull(consentement, "consentement");
            Objects.requireNonNull(retireLe, "retireLe");
            Objects.requireNonNull(envois, "envois");
        }
    }

    public CanalCourrielAvis(UUID id, LocataireId locataire, String destinataire, Etat etat) {
        this.id = Objects.requireNonNull(id, "id");
        this.locataire = Objects.requireNonNull(locataire, "locataire");
        this.destinataire = Objects.requireNonNull(destinataire, "destinataire");
        this.etat = Objects.requireNonNull(etat, "etat");
    }

    /** Canal d'une personne qui n'a jamais consenti : avis dans l'application seulement. */
    public static CanalCourrielAvis applicationSeulement(UUID id, LocataireId locataire, String destinataire) {
        return new CanalCourrielAvis(id, locataire, destinataire, new Etat(Optional.empty(), Optional.empty(), Envois.AUCUN));
    }

    /** Consentement explicite à cet instant, dans cette langue ; un nouveau consentement remplace le précédent. */
    public void consentir(Instant le, LangueAvis langue) {
        etat = new Etat(Optional.of(new Consentement(le, langue, FINALITE)), etat.retireLe(), etat.envois());
    }

    /** Retrait du consentement : plus aucun courriel ; sans consentement en cours, rien ne change. */
    public void retirer(Instant le) {
        if (estConsenti()) {
            etat = new Etat(Optional.empty(), Optional.of(le), etat.envois());
        }
    }

    /**
     * Réserve un envoi à cet instant : la langue du courriel si la personne a consenti et que le plafond de la période n'est pas
     * atteint (une période échue en ouvre une nouvelle) ; vide sinon, et rien ne change.
     */
    public Optional<LangueAvis> reserverEnvoi(Instant le, PlafondCourrielsAvis plafond) {
        Optional<Consentement> consentement = etat.consentement();
        if (consentement.isEmpty()) {
            return Optional.empty();
        }
        Envois envois = etat.envois();
        if (envois.estEchue(le)) {
            etat = new Etat(consentement, etat.retireLe(), new Envois(Optional.of(le), 1));
            return Optional.of(consentement.get().langue());
        }
        if (envois.nombre() >= plafond.parJour()) {
            return Optional.empty();
        }
        etat = new Etat(consentement, etat.retireLe(), new Envois(envois.debut(), envois.nombre() + 1));
        return Optional.of(consentement.get().langue());
    }

    public boolean estConsenti() {
        return etat.consentement().isPresent();
    }

    public UUID id() {
        return id;
    }

    public LocataireId locataire() {
        return locataire;
    }

    public String destinataire() {
        return destinataire;
    }

    public Etat etat() {
        return etat;
    }
}
