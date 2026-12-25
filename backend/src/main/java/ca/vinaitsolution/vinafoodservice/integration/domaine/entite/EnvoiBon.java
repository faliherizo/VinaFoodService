package ca.vinaitsolution.vinafoodservice.integration.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.EnvoiNonRelancable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.politique.PolitiqueResilience;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.EnvoiBonId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.EtatEnvoi;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.FournisseurId;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Envoi d'un bon de commande par l'API du fournisseur (EF-37, ADR 0157) : boîte d'envoi alimentée dans la transaction de la validation,
 * servie hors transaction. Un bon par commande et par avenant (idempotence par numéro de commande et d'avenant, aussi transmis au
 * fournisseur ; VF-92) ; chaque échec
 * programme une reprise à délai croissant, puis l'envoi est abandonné, visible et relançable.
 */
public record EnvoiBon(EnvoiBonId id, LocataireId locataire, Destination destination, Suivi suivi) {

    /**
     * Fournisseur, commande (identifiant et numéro), contenu à transmettre et numéro d'avenant (0 : bon d'origine ; VF-92), figés à la
     * programmation.
     */
    public record Destination(FournisseurId fournisseur, UUID commande, String numeroCommande, String contenu, int avenant) {

        public Destination {
            Objects.requireNonNull(fournisseur, "fournisseur");
            Objects.requireNonNull(commande, "commande");
            Objects.requireNonNull(numeroCommande, "numeroCommande");
            Objects.requireNonNull(contenu, "contenu");
            if (avenant < 0) {
                throw new IllegalArgumentException("Avenant négatif");
            }
        }

        /** Bon d'origine (aucun avenant). */
        public Destination(FournisseurId fournisseur, UUID commande, String numeroCommande, String contenu) {
            this(fournisseur, commande, numeroCommande, contenu, 0);
        }

        /** Clé d'idempotence transmise au fournisseur : le numéro de commande, suivi de {@code -An} pour l'avenant n. */
        public String cleIdempotence() {
            return avenant == 0 ? numeroCommande : numeroCommande + "-A" + avenant;
        }
    }

    /** État, essais faits, prochain essai, dernier code d'échec, programmation et accusé. */
    public record Suivi(EtatEnvoi etat, int essais, Optional<Instant> prochainEssai, Optional<String> dernierCode, Instant programmeLe,
                        Optional<Instant> envoyeLe) {

        public Suivi {
            Objects.requireNonNull(etat, "etat");
            Objects.requireNonNull(prochainEssai, "prochainEssai");
            Objects.requireNonNull(dernierCode, "dernierCode");
            Objects.requireNonNull(programmeLe, "programmeLe");
            Objects.requireNonNull(envoyeLe, "envoyeLe");
            if (essais < 0) {
                throw new IllegalArgumentException("Essais négatifs");
            }
        }
    }

    public EnvoiBon {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(destination, "destination");
        Objects.requireNonNull(suivi, "suivi");
    }

    /** Envoi programmé pour un premier essai immédiat. */
    public static EnvoiBon programmer(EnvoiBonId id, LocataireId locataire, Destination destination, Instant le) {
        return new EnvoiBon(id, locataire, destination, new Suivi(EtatEnvoi.EN_ATTENTE, 0, Optional.of(le), Optional.empty(), le,
                Optional.empty()));
    }

    /** L'envoi attend et son prochain essai est échu. */
    public boolean estDu(Instant maintenant) {
        return suivi.etat() == EtatEnvoi.EN_ATTENTE && suivi.prochainEssai().filter(essai -> !essai.isAfter(maintenant)).isPresent();
    }

    /** Accusé du fournisseur reçu. */
    public EnvoiBon reussir(Instant le) {
        return avec(new Suivi(EtatEnvoi.ENVOYE, Math.addExact(suivi.essais(), 1), Optional.empty(), suivi.dernierCode(),
                suivi.programmeLe(), Optional.of(le)));
    }

    /** Essai échoué : reprise selon la politique, ou abandon quand les essais sont épuisés. */
    public EnvoiBon echouer(String code, Instant le, PolitiqueResilience politique) {
        int essais = Math.addExact(suivi.essais(), 1);
        Optional<Instant> prochain = politique.prochainEssai(essais, le);
        return avec(new Suivi(prochain.isPresent() ? EtatEnvoi.EN_ATTENTE : EtatEnvoi.ABANDONNE, essais, prochain, Optional.of(code),
                suivi.programmeLe(), Optional.empty()));
    }

    /** Essai remis à plus tard sans être compté : le disjoncteur du connecteur est ouvert jusqu'à cet instant. */
    public EnvoiBon differer(Instant jusqua) {
        return avec(new Suivi(suivi.etat(), suivi.essais(), Optional.of(jusqua), suivi.dernierCode(), suivi.programmeLe(),
                suivi.envoyeLe()));
    }

    /**
     * Relance d'un envoi abandonné, demandée par l'administrateur : un nouveau cycle d'essais commence.
     *
     * @throws EnvoiNonRelancable si l'envoi n'est pas abandonné
     */
    public EnvoiBon relancer(Instant le) {
        if (suivi.etat() != EtatEnvoi.ABANDONNE) {
            throw new EnvoiNonRelancable();
        }
        return avec(new Suivi(EtatEnvoi.EN_ATTENTE, 0, Optional.of(le), suivi.dernierCode(), suivi.programmeLe(), Optional.empty()));
    }

    /**
     * Retrait d'un bon remplacé par un avenant, ou d'une commande annulée (VF-92) : un envoi non accusé ne part plus et ne se relance
     * plus ; vide s'il est déjà accusé ou retiré.
     */
    public Optional<EnvoiBon> retirer() {
        if (suivi.etat() == EtatEnvoi.ENVOYE || suivi.etat() == EtatEnvoi.RETIRE) {
            return Optional.empty();
        }
        return Optional.of(avec(new Suivi(EtatEnvoi.RETIRE, suivi.essais(), Optional.empty(), suivi.dernierCode(), suivi.programmeLe(),
                Optional.empty())));
    }

    /** Vrai si l'envoi est abandonné (relançable). */
    public boolean estAbandonne() {
        return suivi.etat() == EtatEnvoi.ABANDONNE;
    }

    private EnvoiBon avec(Suivi nouveau) {
        return new EnvoiBon(id, locataire, destination, nouveau);
    }
}
