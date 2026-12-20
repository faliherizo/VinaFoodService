package ca.vinaitsolution.vinafoodservice.finance.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.service.ControlePrix;
import ca.vinaitsolution.vinafoodservice.finance.domaine.service.Conversion;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.CommandeRattachee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Devise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FactureId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.LigneControlee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.LigneFacture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NumeroFacture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PrixReference;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ReceptionConstatee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SemaineIso;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.TauxApplique;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Valorisation;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Facture d'un fournisseur (EF-43 ; ADR 0147) : un numéro unique chez ce fournisseur, une date, le site livré, la commande qu'elle
 * règle, une devise et de 1 à {@value #LIGNES_MAX} lignes, une par denrée de la commande. Enregistrée en ajout seul : une facture
 * erronée se corrige par la demande qu'elle appelle, jamais en la réécrivant. Son contrôle se calcule à la lecture. Le taux appliqué
 * vers la devise de tenue est figé à la saisie (ADR 0172) : taux 1 pour une facture déjà dans la devise de tenue.
 */
public record FactureFournisseur(FactureId id, LocataireId locataire, Entete entete, List<LigneFacture> lignes, Acte saisie,
                                 TauxApplique taux) {

    public static final int LIGNES_MAX = 100;
    public static final String LIGNES_INVALIDES = "finance.facture.lignes-invalides";
    public static final String QUANTITE_INVALIDE = "finance.facture.quantite-invalide";
    public static final String PRIX_INVALIDE = "finance.facture.prix-invalide";
    public static final String DATE_INVALIDE = "finance.facture.date-invalide";

    /** Numéro et date de la facture, fournisseur et son nom retenu à la saisie, site livré, commande réglée et devise. */
    public record Entete(Emission emission, FournisseurId fournisseur, String fournisseurNom, SiteId site, CommandeRattachee commande,
                         Devise devise) {

        public Entete {
            Objects.requireNonNull(emission, "emission");
            Objects.requireNonNull(fournisseur, "fournisseur");
            Objects.requireNonNull(fournisseurNom, "fournisseurNom");
            Objects.requireNonNull(site, "site");
            Objects.requireNonNull(commande, "commande");
            Objects.requireNonNull(devise, "devise");
        }
    }

    /** Numéro attribué par le fournisseur et date de la facture. */
    public record Emission(NumeroFacture numero, LocalDate date) {

        public Emission {
            Objects.requireNonNull(numero, "numero");
            Objects.requireNonNull(date, "date");
        }
    }

    /** Ligne saisie, avant validation : denrée et son nom, quantité et prix facturés (absents s'ils manquent). */
    public record LigneSaisie(DenreeId denree, String designation, Optional<BigDecimal> quantite, Optional<BigDecimal> prix) {

        public LigneSaisie {
            Objects.requireNonNull(denree, "denree");
            Objects.requireNonNull(designation, "designation");
            Objects.requireNonNull(quantite, "quantite");
            Objects.requireNonNull(prix, "prix");
        }
    }

    public FactureFournisseur {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(entete, "entete");
        lignes = List.copyOf(lignes);
        Objects.requireNonNull(saisie, "saisie");
        Objects.requireNonNull(taux, "taux");
        if (!taux.source().equals(entete.devise())) {
            throw new IllegalArgumentException("taux d'une autre devise que la facture");
        }
    }

    /**
     * Facture saisie : chaque ligne vérifiée, toutes les erreurs rendues ensemble par champ ; la date n'est pas postérieure au jour de
     * la saisie.
     *
     * @throws ValidationEchouee sur {@code lignes}, {@code lignes[i].quantiteFacturee}, {@code lignes[i].prixFacture} ou {@code dateFacture}
     */
    public static FactureFournisseur saisir(Identite identite, Entete entete, Saisie saisie, TauxApplique taux) {
        List<ErreurChamp> erreurs = new ArrayList<>();
        List<LigneFacture> lignes = lignes(Optional.of(entete.emission().date()), saisie, erreurs);
        if (!erreurs.isEmpty()) {
            throw new ValidationEchouee(erreurs);
        }
        return new FactureFournisseur(identite.id(), identite.locataire(), entete, lignes, saisie.par(), taux);
    }

    /** Identifiant de la facture et tenant. */
    public record Identite(FactureId id, LocataireId locataire) {

        public Identite {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(locataire, "locataire");
        }
    }

    /**
     * Erreurs d'une saisie, par champ, sans rien construire : date absente ou postérieure au jour, lignes absentes, trop nombreuses ou
     * en double, quantité ou prix invalides. Sert à rendre toutes les erreurs ensemble avec celles de l'en-tête.
     */
    public static List<ErreurChamp> verifier(Optional<LocalDate> date, Saisie saisie) {
        List<ErreurChamp> erreurs = new ArrayList<>();
        lignes(date, saisie, erreurs);
        return List.copyOf(erreurs);
    }

    /** Qui saisit, quand, le jour de la saisie dans le fuseau du tenant et les lignes saisies. */
    public record Saisie(Acte par, LocalDate aujourdhui, List<LigneSaisie> lignes) {

        public Saisie {
            Objects.requireNonNull(par, "par");
            Objects.requireNonNull(aujourdhui, "aujourdhui");
            lignes = List.copyOf(lignes);
        }
    }

    private static List<LigneFacture> lignes(Optional<LocalDate> date, Saisie saisie, List<ErreurChamp> erreurs) {
        if (date.filter(jour -> !jour.isAfter(saisie.aujourdhui())).isEmpty()) {
            erreurs.add(new ErreurChamp("dateFacture", DATE_INVALIDE));
        }
        List<LigneSaisie> saisies = saisie.lignes();
        Set<DenreeId> vues = new HashSet<>();
        if (saisies.isEmpty() || saisies.size() > LIGNES_MAX || !saisies.stream().allMatch(ligne -> vues.add(ligne.denree()))) {
            erreurs.add(new ErreurChamp("lignes", LIGNES_INVALIDES));
            return List.of();
        }
        List<LigneFacture> lignes = new ArrayList<>();
        for (int rang = 0; rang < saisies.size(); rang++) {
            LigneSaisie ligne = saisies.get(rang);
            BigDecimal quantite = ligne.quantite().filter(LigneFacture::estQuantiteValide).orElse(null);
            BigDecimal prix = ligne.prix().filter(LigneFacture::estPrixValide).orElse(null);
            if (quantite == null) {
                erreurs.add(new ErreurChamp("lignes[" + rang + "].quantiteFacturee", QUANTITE_INVALIDE));
            }
            if (prix == null) {
                erreurs.add(new ErreurChamp("lignes[" + rang + "].prixFacture", PRIX_INVALIDE));
            }
            if (quantite != null && prix != null) {
                lignes.add(new LigneFacture(ligne.denree(), ligne.designation(), quantite, prix));
            }
        }
        return lignes;
    }

    /** Semaine ISO du contrôle : celle de la date de la facture. */
    public SemaineIso semaine() {
        return SemaineIso.de(entete.emission().date());
    }

    /** Montant facturé dans la devise de la facture : somme des lignes, au cent. */
    public BigDecimal montant() {
        return lignes.stream().map(LigneFacture::montant).reduce(BigDecimal.ZERO.setScale(Valorisation.DECIMALES_MONTANT), BigDecimal::add);
    }

    /** Montant dans la devise de tenue : chaque ligne convertie au cent, puis additionnée (ADR 0172). */
    public BigDecimal montantTenue() {
        return Conversion.total(lignes.stream().map(LigneFacture::montant).toList(), taux);
    }

    /**
     * Chaque ligne contrôlée, dans l'ordre, contre la réception et les prix de référence de ses denrées ; le prix facturé est converti
     * dans la devise de tenue avant d'être comparé au prix convenu (ADR 0172).
     */
    public List<LigneControlee> controler(ControlePrix controle, ReceptionConstatee reception, Map<DenreeId, PrixReference> prix) {
        return lignes.stream().map(ligne -> controle.controler(Conversion.ligne(ligne, taux), reception,
                Optional.ofNullable(prix.get(ligne.denree())))).toList();
    }
}
