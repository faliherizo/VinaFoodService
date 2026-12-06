package ca.vinaitsolution.vinafoodservice.synchronisation.application.vue;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.MotifRetourVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.ReceptionHorsLigneVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.PriseHorsLigneVue;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Données d'un site téléchargées sur la tablette (VF-15, ADR 0102) : site, validité, réceptions en cours et motifs de retour (si la
 * personne reçoit au site), prise d'inventaire en cours (si elle compte au site).
 */
public record PaquetSiteVue(SiteTelecharge site, Validite validite, List<ReceptionHorsLigneVue> receptions,
                            List<MotifRetourVue> motifsRetour, Optional<PriseHorsLigneVue> prise) {

    /** Site téléchargé. */
    public record SiteTelecharge(UUID id, String nom) {

        public SiteTelecharge {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(nom, "nom");
        }
    }

    /** Instant du téléchargement, échéance et durée de vie hors ligne du tenant. */
    public record Validite(Instant telechargeLe, Instant valideJusquau, int dureeHeures) {

        public Validite {
            Objects.requireNonNull(telechargeLe, "telechargeLe");
            Objects.requireNonNull(valideJusquau, "valideJusquau");
        }
    }

    public PaquetSiteVue {
        Objects.requireNonNull(site, "site");
        Objects.requireNonNull(validite, "validite");
        receptions = List.copyOf(receptions);
        motifsRetour = List.copyOf(motifsRetour);
        Objects.requireNonNull(prise, "prise");
    }
}
