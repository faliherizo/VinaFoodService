package ca.vinaitsolution.vinafoodservice.finance.application.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.port.CommandesFacturation;
import ca.vinaitsolution.vinafoodservice.finance.application.port.PrixFacturation;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.CommandeFactureeVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.FactureFournisseur;
import ca.vinaitsolution.vinafoodservice.finance.domaine.service.ControlePrix;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.LigneControlee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PrixReference;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ReceptionConstatee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ToleranceEcart;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Contrôle de factures calculé à la lecture (EF-43 ; ADR 0147) : la réception de chaque commande réglée (approvisionnement, une
 * lecture pour toutes), puis les prix de référence au jour de la livraison (tarification, une lecture par facture), puis le verdict de
 * chaque ligne. Rien n'est écrit : un prix ou une réception corrigés changent le contrôle, jamais une demande déjà préparée.
 */
public record ControleFactures(CommandesFacturation commandes, PrixFacturation prix) {

    /** Facture, réception de sa commande et lignes contrôlées, dans l'ordre de la facture. */
    public record FactureControlee(FactureFournisseur facture, ReceptionConstatee reception, List<LigneControlee> lignes) {

        public FactureControlee {
            Objects.requireNonNull(facture, "facture");
            Objects.requireNonNull(reception, "reception");
            lignes = List.copyOf(lignes);
        }
    }

    /** Au plus {@value CommandesFacturation#COMMANDES_MAX} factures, dans leur ordre. */
    public List<FactureControlee> controler(LocataireId locataire, List<FactureFournisseur> factures, ToleranceEcart tolerance) {
        Map<UUID, CommandeFactureeVue> parId = commandesDe(locataire, factures);
        ControlePrix controle = new ControlePrix(tolerance);
        return factures.stream().map(facture -> {
            Optional<CommandeFactureeVue> commande = Optional.ofNullable(parId.get(facture.entete().commande().id()));
            ReceptionConstatee reception = commande.map(ControleFactures::reception).orElse(ReceptionConstatee.NON_ATTESTEE);
            Map<DenreeId, PrixReference> references = reception.livreeLe().map(jour -> references(locataire, facture, commande.orElseThrow(), jour)).orElse(Map.of());
            return new FactureControlee(facture, reception, facture.controler(controle, reception, references));
        }).toList();
    }

    /** Commandes réglées par ces factures (au plus {@value CommandesFacturation#COMMANDES_MAX}), par identifiant, lues en une fois. */
    Map<UUID, CommandeFactureeVue> commandesDe(LocataireId locataire, List<FactureFournisseur> factures) {
        Set<UUID> idsCommandes = factures.stream().map(facture -> facture.entete().commande().id()).collect(Collectors.toSet());
        return commandes.commandes(locataire, idsCommandes).stream()
                .collect(Collectors.toMap(CommandeFactureeVue::id, Function.identity()));
    }

    static ReceptionConstatee reception(CommandeFactureeVue commande) {
        if (!commande.estAttestee()) {
            return ReceptionConstatee.NON_ATTESTEE;
        }
        Map<DenreeId, BigDecimal> recues = new HashMap<>();
        commande.articles().forEach(article -> recues.put(new DenreeId(article.denreeId()),
                article.quantiteRecue().orElse(BigDecimal.ZERO)));
        return new ReceptionConstatee(true, commande.livraison().map(CommandeFactureeVue.Livraison::livreeLe), recues);
    }

    Map<DenreeId, PrixReference> references(LocataireId locataire, FactureFournisseur facture, CommandeFactureeVue commande,
                                                    LocalDate jour) {
        Map<UUID, UUID> articleParDenree = commande.articles().stream()
                .collect(Collectors.toMap(CommandeFactureeVue.Article::denreeId, article -> article.produit().articleId()));
        Map<UUID, PrixReference> parArticle = prix.prix(locataire, new PrixFacturation.Achat(facture.entete().fournisseur(),
                facture.entete().site(), jour), Set.copyOf(articleParDenree.values()));
        Map<DenreeId, PrixReference> parDenree = new HashMap<>();
        articleParDenree.forEach((denree, article) -> Optional.ofNullable(parArticle.get(article))
                .ifPresent(reference -> parDenree.put(new DenreeId(denree), reference)));
        return parDenree;
    }
}
