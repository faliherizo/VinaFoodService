package ca.vinaitsolution.vinafoodservice.finance.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.TransfertIntersite;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Itineraire;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.LigneTransfert;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureTransfert;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NumeroTransfert;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ObjetTransfere;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Quantite;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SeuilApprobation;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SortieLigne;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.TransfertId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.TypeChargeInterneId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Valorisation;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Fabrique des objets du module finance pour les essais (données fictives). */
public final class FinanceFabrique {

    public static final Instant LE = Instant.parse("2026-12-04T14:00:00Z");
    public static final Acteur CHEF = new Acteur("chef-camp");
    public static final Acteur GERANT = new Acteur("gerant-cafeteria");
    public static final Acteur CONSEILLER = new Acteur("conseiller");

    private FinanceFabrique() {
    }

    public static LocataireId locataire() {
        return new LocataireId(UUID.randomUUID());
    }

    public static SiteId site() {
        return new SiteId(UUID.randomUUID());
    }

    public static Itineraire itineraire() {
        return new Itineraire(site(), site());
    }

    public static BigDecimal q(String valeur) {
        return new BigDecimal(valeur);
    }

    public static Modification modification(long versionLue, Acteur auteur) {
        return new Modification(new VersionAgregat(versionLue), auteur, LE.plusSeconds(60));
    }

    /** Ligne de denrée de « quantite » unités au coût unitaire donné. */
    public static LigneTransfert ligne(int rang, String quantite, String cout) {
        return new LigneTransfert(rang, new ObjetTransfere(UUID.randomUUID(), "Farine tout usage", Optional.of(UUID.randomUUID())),
                new Quantite(q(quantite)), Valorisation.de(q(quantite), q(cout)), Optional.empty(), List.of());
    }

    /** Transfert de denrées envoyé par le chef, sous le seuil donné. */
    public static TransfertIntersite transfert(LocataireId locataire, Itineraire itineraire, SeuilApprobation seuil,
                                               List<LigneTransfert> lignes) {
        return transfert(new Numerote(locataire, 1), itineraire, seuil, lignes);
    }

    /** Tenant et rang du numéro T-2026-NNNN d'un transfert d'essai (le numéro est unique dans le tenant). */
    public record Numerote(LocataireId locataire, int rang) {
    }

    /** Transfert de denrées envoyé par le chef, numéroté au rang donné. */
    public static TransfertIntersite transfert(Numerote numerote, Itineraire itineraire, SeuilApprobation seuil, List<LigneTransfert> lignes) {
        LocataireId locataire = numerote.locataire();
        TransfertIntersite.Entete entete = new TransfertIntersite.Entete(NumeroTransfert.de(2026, numerote.rang()), NatureTransfert.DENREES,
                itineraire,
                new TypeChargeInterneId(UUID.randomUUID()));
        return TransfertIntersite.envoyer(new TransfertId(UUID.randomUUID()), locataire, entete,
                new TransfertIntersite.Envoi(new Acte(CHEF, LE), lignes, seuil));
    }

    /** Transfert de 5 kg de farine à 1,80 $, sans seuil, déjà expédié (en transit). */
    public static TransfertIntersite enTransit(LocataireId locataire, Itineraire itineraire) {
        return enTransit(new Numerote(locataire, 1), itineraire);
    }

    /** Transfert en transit numéroté au rang donné. */
    public static TransfertIntersite enTransit(Numerote numerote, Itineraire itineraire) {
        TransfertIntersite transfert = transfert(numerote, itineraire, SeuilApprobation.AUCUN, List.of(ligne(1, "5", "1.80")));
        transfert.expedier(sorties(Valorisation.de(q("5"), q("1.80"))), LE);
        return transfert;
    }

    /** Sorties sans lot, une par valorisation, dans l'ordre des lignes. */
    public static List<SortieLigne> sorties(Valorisation... valorisations) {
        return Arrays.stream(valorisations).map(valeur -> new SortieLigne(valeur, List.of())).toList();
    }

    /** Seuil d'approbation de ce montant. */
    public static SeuilApprobation seuil(String montant) {
        return new SeuilApprobation(Optional.of(q(montant)));
    }
}
