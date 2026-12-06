package ca.vinaitsolution.vinafoodservice.inventaire.application.vue;

import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.NatureMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.OrigineMouvement;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** Mouvement tel que lu du journal ; l'auteur est le sujet de la personne. */
public record MouvementLuVue(UUID id, NatureMouvement nature, UUID denreeId, BigDecimal quantite, UUID uniteId, BigDecimal coutUnitaire,
                             BigDecimal valeur, Optional<UUID> motifId, Optional<String> commentaire, Optional<OrigineMouvement> origine,
                             String auteur, Instant survenuLe) {
}
