package ca.vinaitsolution.vinafoodservice.inventaire.application.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.DenreesInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.validator.AjustementValidation;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.DenreeInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.LotTransfertVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.Lot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.MouvementInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.StockInsuffisant;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.TransfertDejaEcrit;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.BornesQuantite;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DemandeMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Ecriture;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.ImputationLot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.LotId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.NatureMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.OrigineMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PartLot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Position;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.TypeOrigine;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Jambes d'un transfert intersites au journal (VF-23, VF-58 ; ADR 0123, 0124, 0134, 0185) : toutes les lignes d'une jambe sont écrites
 * dans une transaction, sous le verrou de son <strong>seul</strong> site. L'émetteur et le bénéficiaire ne sont jamais verrouillés
 * dans la même transaction (le transfert passe par « en transit ») : aucun ordre de prise entre deux verrous n'est donc à respecter.
 * La sortie consomme les lots désignés puis la politique configurée ; l'entrée crée au bénéficiaire les lots hérités des lots
 * d'origine ; le retour d'un transfert annulé rend à l'émetteur la quantité et la part de chaque lot sorti.
 */
public class EcritureTransferts {

    private final DenreesInventaire denrees;
    private final EnvironnementEcriture environnement;

    /** Tenant, site, provenance (transfert, auteur, instant) et lignes d'une jambe. */
    public record Jambe(LocataireId locataire, SiteId site, Provenance provenance, List<Ligne> lignes) {

        public Jambe {
            Objects.requireNonNull(locataire, "locataire");
            Objects.requireNonNull(site, "site");
            Objects.requireNonNull(provenance, "provenance");
            lignes = List.copyOf(lignes);
        }
    }

    /** Transfert d'origine, personne qui agit, instant du mouvement. */
    public record Provenance(UUID transfert, Acteur auteur, Instant le) {
    }

    /**
     * Denrée, quantité positive en unité principale, coût unitaire (exigé pour une entrée ou un retour) et parts de lots : désignées à
     * la sortie, lots d'origine à l'entrée, lots sortis au retour ; leur somme ne dépasse pas la quantité (le reste est hors lot).
     */
    public record Ligne(DenreeId denree, BigDecimal quantite, Optional<BigDecimal> coutUnitaire, List<PartLot> lots) {

        public Ligne {
            Objects.requireNonNull(denree, "denree");
            Objects.requireNonNull(quantite, "quantite");
            Objects.requireNonNull(coutUnitaire, "coutUnitaire");
            lots = List.copyOf(lots);
        }

        public Ligne(DenreeId denree, BigDecimal quantite, Optional<BigDecimal> coutUnitaire) {
            this(denree, quantite, coutUnitaire, List.of());
        }

        /** Les parts de lots ne dépassent pas la quantité de la ligne. */
        boolean aDesLotsDansSaQuantite() {
            return lots.stream().map(PartLot::quantite).reduce(BigDecimal.ZERO, BigDecimal::add).compareTo(quantite) <= 0;
        }
    }

    /** Ce que le journal a figé pour une denrée : quantité et valeur positives, coût unitaire retenu, lots sortis (sortie seulement). */
    public record Ecrit(DenreeId denree, BigDecimal quantite, BigDecimal coutUnitaire, BigDecimal valeur, List<LotTransfertVue> lots) {

        public Ecrit {
            lots = List.copyOf(lots);
        }
    }

    /** Origine des mouvements de la jambe et denrée connue du catalogue. */
    private record Contexte(OrigineMouvement origine, DenreeInventaireVue denree) {
    }

    /** Une ligne à écrire sous le verrou du site. */
    @FunctionalInterface
    private interface EcritureLigne {
        Ecrit ecrire(Ecriture ecriture, Ligne ligne, Contexte contexte);
    }

    public EcritureTransferts(DenreesInventaire denrees, EnvironnementEcriture environnement) {
        this.denrees = denrees;
        this.environnement = environnement;
    }

    /**
     * @throws StockInsuffisant   si une quantité dépasse le théorique de sa denrée au site
     * @throws ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.LotInsuffisant si un lot désigné manque
     * @throws TransfertDejaEcrit si la sortie de ce transfert est déjà au journal
     */
    public List<Ecrit> sortir(Jambe jambe) {
        return ecrire(jambe, new OrigineMouvement(TypeOrigine.TRANSFERT, jambe.provenance().transfert()), this::sortirLigne);
    }

    /** @throws TransfertDejaEcrit si l'entrée de ce transfert est déjà au journal */
    public List<Ecrit> entrer(Jambe jambe) {
        return ecrire(jambe, new OrigineMouvement(TypeOrigine.TRANSFERT, jambe.provenance().transfert()), (ecriture, ligne, contexte) -> {
            MouvementInventaire entree = entrerLigne(ecriture, ligne, contexte);
            environnement.ecriture().lots().recevoir(ecriture, ligne.denree(), ligne.lots(), entree.id());
            return ecrit(ligne, entree, List.of());
        });
    }

    /** @throws TransfertDejaEcrit si le retour de ce transfert est déjà au journal */
    public List<Ecrit> retourner(Jambe jambe) {
        return ecrire(jambe, OrigineMouvement.retourTransfert(jambe.provenance().transfert()), (ecriture, ligne, contexte) -> {
            MouvementInventaire retour = entrerLigne(ecriture, ligne, contexte);
            environnement.ecriture().lots().restituer(ecriture, ligne.denree(), ligne.lots(), retour.id());
            return ecrit(ligne, retour, List.of());
        });
    }

    private List<Ecrit> ecrire(Jambe jambe, OrigineMouvement origine, EcritureLigne ecritureLigne) {
        Map<DenreeId, DenreeInventaireVue> connues = connues(jambe);
        Provenance provenance = jambe.provenance();
        Ecriture ecriture = new Ecriture(jambe.locataire(), jambe.site(), provenance.auteur(), provenance.le());
        return environnement.serialisation().sousVerrou(jambe.locataire(), jambe.site(), () -> jambe.lignes().stream().map(ligne -> {
            if (environnement.ecriture().existe(ecriture.locataire(), ecriture.site(), origine, ligne.denree())) {
                throw new TransfertDejaEcrit();
            }
            return ecritureLigne.ecrire(ecriture, ligne, new Contexte(origine, connues.get(ligne.denree())));
        }).toList());
    }

    private Ecrit sortirLigne(Ecriture ecriture, Ligne ligne, Contexte contexte) {
        EcritureMouvements journal = environnement.ecriture();
        Position position = journal.position(ecriture.locataire(), ecriture.site(), ligne.denree());
        if (position.quantite().compareTo(ligne.quantite()) < 0) {
            throw new StockInsuffisant();
        }
        EcritureMouvements.Ecrit sortie = journal.ajouter(ecriture, demande(ligne, ligne.quantite().negate(), Optional.empty(), contexte),
                position, ligne.lots());
        return ecrit(ligne, sortie.mouvement(), lotsSortis(ecriture.locataire(), sortie.imputations()));
    }

    private MouvementInventaire entrerLigne(Ecriture ecriture, Ligne ligne, Contexte contexte) {
        return environnement.ecriture().ajouter(ecriture, demande(ligne, ligne.quantite(), ligne.coutUnitaire(), contexte));
    }

    private static DemandeMouvement demande(Ligne ligne, BigDecimal signee, Optional<BigDecimal> cout, Contexte contexte) {
        return new DemandeMouvement(ligne.denree(), NatureMouvement.TRANSFERT, signee, contexte.denree().conversions().unitePrincipale(),
                cout, DemandeMouvement.Justification.parOrigine(contexte.origine()));
    }

    private static Ecrit ecrit(Ligne ligne, MouvementInventaire mouvement, List<LotTransfertVue> lots) {
        return new Ecrit(ligne.denree(), ligne.quantite(), mouvement.valorisation().coutUnitaire(),
                mouvement.valorisation().valeur().abs(), lots);
    }

    /** Lots sortis dans l'ordre de leur consommation, une part par lot (un lot désigné peut aussi être pris par la politique). */
    private List<LotTransfertVue> lotsSortis(LocataireId locataire, List<ImputationLot> imputations) {
        Map<LotId, BigDecimal> parts = new LinkedHashMap<>();
        imputations.forEach(imputation -> parts.merge(imputation.lot(), imputation.quantite().negate(), BigDecimal::add));
        RegistreLots registre = environnement.ecriture().lots();
        return parts.entrySet().stream().map(part -> {
            Lot lot = registre.lot(locataire, part.getKey()).orElseThrow();
            return new LotTransfertVue(lot.id().valeur(), lot.caracteristiques().numero(), lot.caracteristiques().peremption(),
                    lot.congeleLe(), part.getValue());
        }).toList();
    }

    private Map<DenreeId, DenreeInventaireVue> connues(Jambe jambe) {
        Map<DenreeId, DenreeInventaireVue> connues = denrees.denrees(jambe.locataire(),
                jambe.lignes().stream().map(Ligne::denree).collect(Collectors.toSet()));
        boolean valide = jambe.lignes().stream().allMatch(ligne -> connues.containsKey(ligne.denree())
                && ligne.quantite().signum() > 0 && BornesQuantite.dansLesBornes(ligne.quantite()) && ligne.aDesLotsDansSaQuantite());
        if (!valide) {
            throw ValidationEchouee.surLeChamp("lignes", AjustementValidation.DENREE_INCONNUE);
        }
        return connues;
    }
}
