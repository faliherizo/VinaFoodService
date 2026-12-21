package ca.vinaitsolution.vinafoodservice.finance.application.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.port.CommandesFacturation;
import ca.vinaitsolution.vinafoodservice.finance.application.port.PrixFacturesPublies;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.CommandeFactureeVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.PrixFactureePublieVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.FactureFournisseur;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.FactureRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FiltrePeriodeFactures;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.LigneFacture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PrixReference;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ReceptionConstatee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Rapprochement des prix facturés pour les autres modules (VF-60, EF-63) : les factures datées de la période aux sites demandés, leurs
 * commandes lues par lots de {@value #LOT} (la borne du port de l'approvisionnement), puis, pour chaque facture dont la réception est
 * attestée, les prix de référence au jour de la livraison — exactement ceux du contrôle hebdomadaire (ADR 0147). Seules les lignes
 * dont la référence est un prix convenu au contrat sont rendues : un prix de liste n'est pas un accord du fournisseur. Les deux prix
 * sont exprimés par unité de commande du même article : aucune conversion n'est nécessaire (ADR 0103).
 */
public record RapprochementPrixFactures(FactureRepository factures, ControleFactures controle) {

    /** Commandes lues au plus par lecture de l'approvisionnement. */
    static final int LOT = CommandesFacturation.COMMANDES_MAX;

    public RapprochementPrixFactures {
        Objects.requireNonNull(factures, "factures");
        Objects.requireNonNull(controle, "controle");
    }

    /** @throws IllegalArgumentException au-delà de {@value PrixFacturesPublies#FACTURES_MAX} factures (jamais tronqué) */
    public Map<UUID, List<PrixFactureePublieVue>> lignes(LocataireId locataire, PrixFacturesPublies.Demande demande) {
        Set<SiteId> sites = demande.sites().stream().map(SiteId::new).collect(Collectors.toSet());
        if (sites.isEmpty()) {
            return Map.of();
        }
        List<FactureFournisseur> lues = factures.dansLaPeriode(locataire, new FiltrePeriodeFactures(demande.du(), demande.au(), sites,
                PrixFacturesPublies.FACTURES_MAX + 1));
        if (lues.size() > PrixFacturesPublies.FACTURES_MAX) {
            throw new IllegalArgumentException("Plus de " + PrixFacturesPublies.FACTURES_MAX + " factures à rapprocher");
        }
        Map<UUID, List<PrixFactureePublieVue>> parSite = new LinkedHashMap<>();
        for (int debut = 0; debut < lues.size(); debut += LOT) {
            List<FactureFournisseur> lot = lues.subList(debut, Math.min(debut + LOT, lues.size()));
            Map<UUID, CommandeFactureeVue> commandes = controle.commandesDe(locataire, lot);
            lot.forEach(facture -> rapprocher(locataire, facture, Optional.ofNullable(commandes.get(facture.entete().commande().id())))
                    .forEach(ligne -> parSite.computeIfAbsent(facture.entete().site().valeur(), site -> new ArrayList<>()).add(ligne)));
        }
        return parSite;
    }

    private List<PrixFactureePublieVue> rapprocher(LocataireId locataire, FactureFournisseur facture,
                                                   Optional<CommandeFactureeVue> commande) {
        ReceptionConstatee reception = commande.map(ControleFactures::reception).orElse(ReceptionConstatee.NON_ATTESTEE);
        Optional<LocalDate> livreeLe = reception.livreeLe().filter(jour -> reception.estAttestee());
        if (livreeLe.isEmpty()) {
            return List.of();
        }
        Map<DenreeId, PrixReference> references = controle.references(locataire, facture, commande.orElseThrow(), livreeLe.get());
        PrixFactureePublieVue.Facture entete = entete(facture, livreeLe.get());
        return facture.lignes().stream().flatMap(ligne -> Optional.ofNullable(references.get(ligne.denree()))
                .filter(PrixReference::estConvenu).map(reference -> vue(entete, ligne, reference)).stream()).toList();
    }

    private static PrixFactureePublieVue.Facture entete(FactureFournisseur facture, LocalDate livreeLe) {
        FactureFournisseur.Entete entete = facture.entete();
        return new PrixFactureePublieVue.Facture(facture.id().valeur(), entete.emission().numero().valeur(), entete.emission().date(),
                entete.fournisseurNom(), entete.commande().numero(), livreeLe);
    }

    private static PrixFactureePublieVue vue(PrixFactureePublieVue.Facture facture, LigneFacture ligne, PrixReference reference) {
        return new PrixFactureePublieVue(facture, ligne.denree().valeur(), ligne.designation(), ligne.quantite(),
                new PrixFactureePublieVue.Prix(ligne.prix(), reference.prix(), reference.tolerancePourcentage().orElse(BigDecimal.ZERO),
                        reference.accord().orElse("")));
    }
}
