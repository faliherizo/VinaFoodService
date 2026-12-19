package ca.vinaitsolution.vinafoodservice.synchronisation.application.vue;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.MotifRetourVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.ReceptionHorsLigneVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.CongelationHorsLigneVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.DenreeLotHorsLigneVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.PriseHorsLigneVue;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.LieuStockageVue;
import ca.vinaitsolution.vinafoodservice.production.application.vue.JourneeHorsLigneVue;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Données d'un site téléchargées sur la tablette (VF-15, ADR 0102) : site, validité, réceptions en cours et motifs de retour (si la
 * personne reçoit au site), prise d'inventaire en cours (si elle compte au site) ; registres du site (VF-40), chacun joint à qui peut
 * y écrire.
 */
public record PaquetSiteVue(SiteTelecharge site, Validite validite, List<ReceptionHorsLigneVue> receptions,
                            List<MotifRetourVue> motifsRetour, Optional<PriseHorsLigneVue> prise, Registres registres) {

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

    /**
     * Registres du site (VF-40) : lieux de stockage (à qui enregistre la production ou écrit à l'inventaire), journée de production (à
     * qui l'enregistre), registre de congélation et denrées en stock pour les lots (à qui écrit à l'inventaire).
     */
    public record Registres(List<LieuStockageVue> lieux, Optional<JourneeHorsLigneVue> production,
                            Optional<CongelationHorsLigneVue> congelation, Optional<List<DenreeLotHorsLigneVue>> lots) {

        /** Aucun registre : la personne n'écrit à aucun d'eux au site. */
        public static final Registres AUCUN = new Registres(List.of(), Optional.empty(), Optional.empty(), Optional.empty());

        public Registres {
            lieux = List.copyOf(lieux);
            Objects.requireNonNull(production, "production");
            Objects.requireNonNull(congelation, "congelation");
            lots = lots.map(List::copyOf);
        }
    }

    public PaquetSiteVue {
        Objects.requireNonNull(site, "site");
        Objects.requireNonNull(validite, "validite");
        receptions = List.copyOf(receptions);
        motifsRetour = List.copyOf(motifsRetour);
        Objects.requireNonNull(prise, "prise");
        Objects.requireNonNull(registres, "registres");
    }
}
