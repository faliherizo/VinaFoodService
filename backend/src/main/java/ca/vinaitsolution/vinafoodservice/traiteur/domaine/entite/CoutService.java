package ca.vinaitsolution.vinafoodservice.traiteur.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.evenement.ServiceTraiteurChiffre;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.exception.TransitionInvalide;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.Besoin;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.CategorieImputation;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.DemandeId;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.EtatDemandeTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.SiteId;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/**
 * Coût de revient d'un service de traiteur servi (ADR 0176), établi une fois, au service, et jamais modifié : valeur des sorties
 * d'inventaire de la demande, plus le forfait par personne de son type × personnes, au cent. Il porte la catégorie budgétaire en
 * vigueur au service et la référence qui relie la demande à son écriture au journal de la finance.
 */
public record CoutService(Identite identite, Chiffrage chiffrage, CategorieImputation categorie, Instant etabliLe) {

    /** Préfixe de la référence d'imputation : l'origine est lisible au journal de la finance. */
    public static final String PREFIXE_REFERENCE = "TRAITEUR-";
    private static final int CARACTERES_REFERENCE = 8;
    private static final int DECIMALES = 2;

    /** Tenant, demande servie et site qui l'a servie. */
    public record Identite(LocataireId locataire, DemandeId demande, SiteId site) {

        public Identite {
            Objects.requireNonNull(locataire, "locataire");
            Objects.requireNonNull(demande, "demande");
            Objects.requireNonNull(site, "site");
        }
    }

    /** Valeur des sorties d'inventaire, forfait par personne et personnes servies ; montants positifs ou nuls, au cent. */
    public record Chiffrage(BigDecimal valeurSorties, BigDecimal forfaitParPersonne, int personnes) {

        public Chiffrage {
            Objects.requireNonNull(valeurSorties, "valeurSorties");
            Objects.requireNonNull(forfaitParPersonne, "forfaitParPersonne");
            if (valeurSorties.signum() < 0 || forfaitParPersonne.signum() < 0 || personnes < 1 || personnes > Besoin.PERSONNES_MAX) {
                throw new IllegalArgumentException("Chiffrage d'un service hors bornes");
            }
            valeurSorties = valeurSorties.setScale(DECIMALES, RoundingMode.HALF_UP);
            forfaitParPersonne = forfaitParPersonne.setScale(DECIMALES, RoundingMode.HALF_UP);
        }

        /** Coût de revient : sorties + forfait × personnes. */
        public BigDecimal montant() {
            return valeurSorties.add(forfaitParPersonne.multiply(BigDecimal.valueOf(personnes)));
        }
    }

    public CoutService {
        Objects.requireNonNull(identite, "identite");
        Objects.requireNonNull(chiffrage, "chiffrage");
        Objects.requireNonNull(categorie, "categorie");
        Objects.requireNonNull(etabliLe, "etabliLe");
    }

    /**
     * Chiffre une demande servie au tarif d'imputation du tenant.
     *
     * @throws TransitionInvalide si la demande n'est pas servie
     */
    public static CoutService etablir(DemandeTraiteur servie, BigDecimal valeurSorties, ImputationTraiteur.Reglages tarif, Instant le) {
        if (servie.etat() != EtatDemandeTraiteur.SERVIE) {
            throw new TransitionInvalide();
        }
        DemandeTraiteur.Identite demande = servie.identite();
        return new CoutService(new Identite(demande.locataire(), demande.id(), demande.site()), new Chiffrage(valeurSorties,
                tarif.forfait(servie.besoin().type()), servie.besoin().personnes()), tarif.categorie(), le);
    }

    /** Référence lisible de l'imputation : préfixe et huit premiers caractères de l'identifiant de la demande. */
    public String reference() {
        return PREFIXE_REFERENCE + identite.demande().valeur().toString().substring(0, CARACTERES_REFERENCE).toUpperCase(Locale.ROOT);
    }

    /** Événement à publier pour la finance ; vide si la catégorie n'impute rien ou si le coût est nul (rien à inscrire). */
    public Optional<ServiceTraiteurChiffre> imputation() {
        if (!categorie.estImputee() || chiffrage.montant().signum() == 0) {
            return Optional.empty();
        }
        return Optional.of(new ServiceTraiteurChiffre(identite.locataire(), identite.demande().valeur(), identite.site().valeur(),
                new ServiceTraiteurChiffre.Imputation(categorie.name(), chiffrage.montant(), reference(), etabliLe)));
    }
}
