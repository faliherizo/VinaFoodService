package ca.vinaitsolution.vinafoodservice.inventaire.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.MouvementTransfertVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.PositionTransfertVue;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Port publié aux transactions intersites (VF-23, EF-54 ; ADR 0134) : chaque jambe d'un transfert de denrées est un mouvement de
 * nature {@code TRANSFERT} au journal (ADR 0123), écrit sous le verrou de son seul site. La sortie au site émetteur est valorisée au
 * coût moyen pondéré de sa position (ADR 0124) ; l'entrée au site bénéficiaire porte le coût unitaire de la sortie. Les quantités
 * sont dans l'unité principale de chaque denrée. Aucune portée d'utilisateur n'est appliquée : le module appelant contrôle la sienne.
 */
public interface TransfertsInventaire {

    /** Lignes au plus par jambe (et denrées au plus par lecture des positions). */
    int LIGNES_MAX = 100;

    /**
     * Quantité théorique et coût moyen de ces denrées au site (UUID textuel), pour estimer un transfert ; une denrée sans mouvement au
     * site est absente.
     *
     * @throws IllegalArgumentException au-delà de {@value #LIGNES_MAX} denrées
     */
    @ReferentielBorne
    List<PositionTransfertVue> positions(LocataireId locataire, String siteId, Set<UUID> denrees);

    /**
     * Sortie au site émetteur, valorisée au coût moyen pondéré de la position lue sous le verrou ; toutes les lignes ou aucune.
     *
     * @throws ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.StockInsuffisant si une denrée manque au théorique
     * @throws ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.TransfertDejaEcrit si cette jambe a déjà été écrite
     */
    List<MouvementTransfertVue> sortir(LocataireId locataire, Jambe jambe);

    /**
     * Entrée au site bénéficiaire, au coût unitaire porté par chaque ligne (exigé).
     *
     * @throws ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.TransfertDejaEcrit si cette jambe a déjà été écrite
     */
    List<MouvementTransfertVue> entrer(LocataireId locataire, Jambe jambe);

    /** Site (UUID textuel), transfert d'origine, personne qui agit, instant du mouvement et lignes (une par denrée). */
    record Jambe(String siteId, UUID transfert, Acteur auteur, Instant survenuLe, List<LigneJambe> lignes) {

        public Jambe {
            Objects.requireNonNull(siteId, "siteId");
            Objects.requireNonNull(transfert, "transfert");
            Objects.requireNonNull(auteur, "auteur");
            Objects.requireNonNull(survenuLe, "survenuLe");
            lignes = List.copyOf(lignes);
            if (lignes.isEmpty() || lignes.size() > LIGNES_MAX) {
                throw new IllegalArgumentException("une jambe de transfert porte de 1 à " + LIGNES_MAX + " lignes");
            }
        }
    }

    /** Denrée, quantité positive dans son unité principale, coût unitaire (exigé pour une entrée). */
    record LigneJambe(UUID denreeId, BigDecimal quantite, Optional<BigDecimal> coutUnitaire) {

        public LigneJambe {
            Objects.requireNonNull(denreeId, "denreeId");
            Objects.requireNonNull(quantite, "quantite");
            Objects.requireNonNull(coutUnitaire, "coutUnitaire");
        }
    }
}
