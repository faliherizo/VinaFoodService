package ca.vinaitsolution.vinafoodservice.integration.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.integration.domaine.politique.PolitiqueResilience;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * État d'exploitation d'un connecteur, tenu par les échanges sortants (VF-28) : dernier succès, dernier échec et son code, échecs
 * consécutifs, disjoncteur (ouvert jusqu'à un instant : aucun appel avant) et prochain tirage planifié des prix.
 */
public record SanteConnecteur(Optional<Instant> dernierSucces, Optional<Echec> dernierEchec, int echecsConsecutifs,
                              Optional<Instant> ouvertJusqua, Optional<Instant> prochainTirage) {

    public static final SanteConnecteur NEUVE = new SanteConnecteur(Optional.empty(), Optional.empty(), 0, Optional.empty(),
            Optional.empty());

    /** Instant et code stable d'un échec ; jamais de message du fournisseur ni de donnée personnelle. */
    public record Echec(Instant le, String code) {

        public Echec {
            Objects.requireNonNull(le, "le");
            Objects.requireNonNull(code, "code");
        }
    }

    public SanteConnecteur {
        Objects.requireNonNull(dernierSucces, "dernierSucces");
        Objects.requireNonNull(dernierEchec, "dernierEchec");
        Objects.requireNonNull(ouvertJusqua, "ouvertJusqua");
        Objects.requireNonNull(prochainTirage, "prochainTirage");
        if (echecsConsecutifs < 0) {
            throw new IllegalArgumentException("Échecs consécutifs négatifs");
        }
    }

    public SanteConnecteur apresSucces(Instant le) {
        return new SanteConnecteur(Optional.of(le), dernierEchec, 0, Optional.empty(), prochainTirage);
    }

    /** Un échec de plus ; au seuil de la politique, le disjoncteur s'ouvre pour la pause prévue. */
    public SanteConnecteur apresEchec(Echec echec, PolitiqueResilience politique) {
        int echecs = Math.addExact(echecsConsecutifs, 1);
        Optional<Instant> ouvert = echecs >= politique.seuilDisjoncteur() ? Optional.of(echec.le().plus(politique.pauseDisjoncteur()))
                : ouvertJusqua;
        return new SanteConnecteur(dernierSucces, Optional.of(echec), echecs, ouvert, prochainTirage);
    }

    public SanteConnecteur programmer(Optional<Instant> tirage) {
        return new SanteConnecteur(dernierSucces, dernierEchec, echecsConsecutifs, ouvertJusqua, tirage);
    }

    public boolean estOuvert(Instant maintenant) {
        return ouvertJusqua.filter(maintenant::isBefore).isPresent();
    }

    /** En erreur : le dernier échange a échoué (aucun succès depuis le dernier échec). */
    public boolean estEnErreur() {
        return echecsConsecutifs > 0;
    }
}
