package ca.vinaitsolution.vinafoodservice.finance.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.DemandeAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.FactureFournisseur;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.CommandeRattachee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.DemandeId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Devise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FacteursEcart;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FactureId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Justification;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.LigneAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.LigneFacture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NumeroAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NumeroFacture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.TauxApplique;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SourcePrixConvenu;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Fabrique des factures fournisseur et des demandes de crédit ou de charge pour les essais (VF-21, données fictives). */
public final class ControlePrixFabrique {

    public static final Instant LE = Instant.parse("2026-12-01T15:00:00Z");
    public static final LocalDate JOUR = LocalDate.of(2026, 11, 30);
    public static final Acteur ACHETEUR = new Acteur("conseiller-achats");
    public static final Acteur VERIFICATRICE = new Acteur("conseillere-alimentation");
    public static final String POULET = "Poitrine de poulet désossée";

    private ControlePrixFabrique() {
    }

    public static BigDecimal q(String valeur) {
        return new BigDecimal(valeur);
    }

    public static DenreeId denree() {
        return new DenreeId(UUID.randomUUID());
    }

    public static Modification modification(long versionLue, Acteur auteur) {
        return new Modification(new VersionAgregat(versionLue), auteur, LE.plusSeconds(60 * (versionLue + 1)));
    }

    /** Destination d'une facture : fournisseur et site. */
    public record Destination(FournisseurId fournisseur, SiteId site) {

        public static Destination nouvelle() {
            return new Destination(new FournisseurId(UUID.randomUUID()), new SiteId(UUID.randomUUID()));
        }
    }

    /** En-tête d'une facture du fournisseur, datée du jour donné, rattachée à une commande fictive. */
    public static FactureFournisseur.Entete entete(String numero, LocalDate date, Destination destination) {
        return new FactureFournisseur.Entete(new FactureFournisseur.Emission(new NumeroFacture(numero), date), destination.fournisseur(),
                "Distribution Nord (fictive)", destination.site(), new CommandeRattachee(UUID.randomUUID(), "C-2026-0004"), Devise.CAD);
    }

    /** Facture d'essai, déjà valide, des lignes données. */
    public static FactureFournisseur facture(LocataireId locataire, FactureFournisseur.Entete entete, List<LigneFacture> lignes) {
        return new FactureFournisseur(new FactureId(UUID.randomUUID()), locataire, entete, lignes, new Acte(ACHETEUR, LE),
                TauxApplique.identite(entete.devise(), entete.emission().date()));
    }

    /** Facture d'essai dans une devise étrangère, convertie au taux donné vers la devise de tenue. */
    public static FactureFournisseur facture(LocataireId locataire, FactureFournisseur.Entete entete, List<LigneFacture> lignes,
                                             TauxApplique taux) {
        return new FactureFournisseur(new FactureId(UUID.randomUUID()), locataire, entete, lignes, new Acte(ACHETEUR, LE), taux);
    }

    public static LigneFacture ligne(DenreeId denree, String quantite, String prix) {
        return new LigneFacture(denree, POULET, q(quantite), q(prix));
    }

    /** Ligne retenue d'un écart de prix (quantités égales) au prix convenu de 88,00 $ du contrat. */
    public static LigneAjustement ajustement(DenreeId denree, String ecart) {
        return new LigneAjustement(denree, POULET, q(ecart), new FacteursEcart(new FacteursEcart.Prix(q("88.0000"), SourcePrixConvenu.CONTRAT,
                q("92.0000")), new FacteursEcart.Quantites(q("3.000"), q("3.000")), q(ecart), q("0.00")));
    }

    /** Demande préparée par l'acheteur, sur la facture et les lignes données, au rang donné. */
    public static DemandeAjustement demande(LocataireId locataire, FactureFournisseur facture, int rang, List<LigneAjustement> lignes) {
        FactureFournisseur.Entete entete = facture.entete();
        return DemandeAjustement.preparer(new DemandeId(UUID.randomUUID()), locataire, new DemandeAjustement.Preparation(
                new DemandeAjustement.Origine(facture.id(), entete.fournisseur(), entete.site()), entete.devise(), lignes,
                new Justification("Prix facturé au-dessus du prix convenu"), new Acte(ACHETEUR, LE)),
                nature -> NumeroAjustement.de(nature, 2026, rang));
    }
}
