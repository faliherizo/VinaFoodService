package ca.vinaitsolution.vinafoodservice.finance.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Envoi d'un transfert intersites tel que saisi : chaque champ peut manquer, la validation le dit, champ par champ. */
public record EnvoyerTransfertCommande(LocataireId locataire, Entete entete, List<Ligne> lignes, Acteur auteur) {

    /** Nature, site émetteur, site bénéficiaire et type de charge interne saisis. */
    public record Entete(Optional<String> nature, Optional<UUID> siteEmetteur, Optional<UUID> siteBeneficiaire,
                         Optional<UUID> typeCharge) {
    }

    /**
     * Objet (denrée ou mets selon la nature), quantité (unité principale ou portions) et lots désignés de la denrée (VF-58) : aucun,
     * la sortie suit premier périmé, premier sorti.
     */
    public record Ligne(Optional<UUID> objet, Optional<BigDecimal> quantite, List<LotDesigne> lots) {

        public Ligne {
            lots = List.copyOf(lots);
        }

        /** Ligne sans lot désigné. */
        public Ligne(Optional<UUID> objet, Optional<BigDecimal> quantite) {
            this(objet, quantite, List.of());
        }
    }

    /** Lot désigné et quantité qui en sort, tels que saisis. */
    public record LotDesigne(Optional<UUID> lot, Optional<BigDecimal> quantite) {
    }

    public EnvoyerTransfertCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(entete, "entete");
        lignes = List.copyOf(lignes);
        Objects.requireNonNull(auteur, "auteur");
    }
}
