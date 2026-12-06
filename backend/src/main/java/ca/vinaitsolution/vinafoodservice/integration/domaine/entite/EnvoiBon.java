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
 * servie hors transaction. Un bon par commande (idempotence par numéro de commande, aussi transmis au fournisseur) ; chaque échec
 * programme une reprise à délai croissant, puis l'envoi est abandonné, visible et relançable.
 */
public record EnvoiBon(EnvoiBonId id, LocataireId locataire, Destination destination, Suivi suivi) {

    /** Fournisseur, commande (identifiant et numéro) et contenu à transmettre, figés à la programmation. */
    public record Destination(FournisseurId fournisseur, UUID commande, String numeroCommande, String contenu) {

        public Destination {
            Objects.requireNonNull(fournisseur, "fournisseur");
            Objects.requireNonNull(commande, "commande");
            Objects.requireNonNull(numeroCommande, "numeroCommande");
            Objects.requireNonNull(contenu, "contenu");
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

    private EnvoiBon avec(Suivi nouveau) {
        return new EnvoiBon(id, locataire, destination, nouveau);
    }
}
