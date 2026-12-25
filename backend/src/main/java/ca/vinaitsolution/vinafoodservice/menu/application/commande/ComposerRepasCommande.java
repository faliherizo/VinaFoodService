package ca.vinaitsolution.vinafoodservice.menu.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Nouveaux choix d'un repas du cycle, dans l'ordre servi (vide : le repas est effacé), sur la version lue du cycle. */
public record ComposerRepasCommande(LocataireId locataire, CycleId cycle, Repas repas, Optional<String> motif, VersionAgregat versionLue,
                                    Acteur auteur) {

    /**
     * Repas visé, ses choix saisis et les variantes servies de ses mets (VF-89) ; un élément absent ({@code null}) est gardé à son rang
     * pour que la validation le nomme.
     */
    public record Repas(int jour, UUID typeRepasId, List<UUID> choix, List<VarianteSaisie> variantes) {

        public Repas {
            choix = Collections.unmodifiableList(new ArrayList<>(choix));
            variantes = Collections.unmodifiableList(new ArrayList<>(variantes));
        }

        /** Repas dont chaque mets est servi selon sa composition prévue. */
        public Repas(int jour, UUID typeRepasId, List<UUID> choix) {
            this(jour, typeRepasId, choix, List.of());
        }
    }

    /** Variante servie d'un mets, telle que saisie : la denrée retenue par rang d'ingrédient ; liste absente : aucune substitution. */
    public record VarianteSaisie(UUID recetteId, List<SubstitutionSaisie> substitutions) {

        public VarianteSaisie {
            substitutions = substitutions == null ? null : Collections.unmodifiableList(new ArrayList<>(substitutions));
        }
    }

    /** Rang d'ingrédient (à partir de 1) et denrée servie, tels que saisis. */
    public record SubstitutionSaisie(Integer rang, UUID denreeId) {
    }
}
