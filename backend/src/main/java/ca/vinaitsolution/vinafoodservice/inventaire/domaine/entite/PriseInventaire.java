package ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.AucunComptage;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.EcartsAConfirmer;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.PriseTerminee;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Comptage;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Ecart;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.EtatPrise;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PeriodiciteId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PriseId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SeuilEcart;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Prise d'inventaire d'un site (EF-32) : les denrées à compter, leurs comptes, le contrôle de cohérence d'un écart hors seuil
 * (EF-63) et la terminaison, qui fige les écarts constatés ; les écarts deviennent des ajustements du journal (ADR 0123).
 */
public record PriseInventaire(LocataireId locataire, PriseId id, Entete entete, EtatPrise etat, Optional<Instant> termineeLe,
                              Map<DenreeId, LigneComptage> lignes) {

    /** Site, périodicité, et qui l'a commencée, quand. */
    public record Entete(SiteId site, PeriodiciteId periodicite, Acteur commenceePar, Instant commenceeLe) {

        public Entete {
            Objects.requireNonNull(site, "site");
            Objects.requireNonNull(periodicite, "periodicite");
            Objects.requireNonNull(commenceePar, "commenceePar");
            Objects.requireNonNull(commenceeLe, "commenceeLe");
        }
    }

    public PriseInventaire {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(entete, "entete");
        Objects.requireNonNull(etat, "etat");
        Objects.requireNonNull(termineeLe, "termineeLe");
        lignes = Collections.unmodifiableMap(new LinkedHashMap<>(lignes));
    }

    /** Prise en cours sur les denrées à compter (celles qui ont une position au site). */
    public static PriseInventaire commencer(LocataireId locataire, PriseId id, Entete entete, Collection<DenreeId> aCompter) {
        return new PriseInventaire(locataire, id, entete, EtatPrise.EN_COURS, Optional.empty(),
                aCompter.stream().collect(Collectors.toMap(Function.identity(), LigneComptage::aCompter, (a, b) -> a,
                        LinkedHashMap::new)));
    }

    /**
     * Enregistre le compte d'une denrée (une denrée hors de la liste s'y ajoute) ; un écart hors seuil non confirmé laisse la ligne à
     * confirmer.
     *
     * @throws PriseTerminee si la prise est terminée
     */
    public PriseInventaire compter(DenreeId denree, Ecart ecart, SeuilEcart seuil, Comptage comptage) {
        exigerEnCours();
        boolean estConfirme = comptage.estConfirme() || !ecart.estHorsSeuil(seuil);
        Comptage retenu = new Comptage(ecart.compte(), estConfirme, comptage.par(), comptage.le());
        Map<DenreeId, LigneComptage> nouvelles = new LinkedHashMap<>(lignes);
        nouvelles.put(denree, new LigneComptage(denree, Optional.of(retenu), Optional.of(ecart)));
        return new PriseInventaire(locataire, id, entete, etat, termineeLe, nouvelles);
    }

    /**
     * Termine la prise. Chaque écart reste celui constaté au compte (compté − théorique de cet instant) : un mouvement écrit entre
     * le compte et la terminaison n'est donc ni absorbé par l'ajustement ni soustrait au contrôle du seuil (ADR 0123).
     *
     * @throws PriseTerminee    si elle l'est déjà
     * @throws AucunComptage    si aucune ligne n'est comptée
     * @throws EcartsAConfirmer si un compte hors seuil n'est pas confirmé
     */
    public PriseInventaire terminer(Instant le) {
        exigerEnCours();
        if (comptees() == 0) {
            throw new AucunComptage();
        }
        if (aConfirmer() > 0) {
            throw new EcartsAConfirmer();
        }
        return new PriseInventaire(locataire, id, entete, EtatPrise.TERMINEE, Optional.of(le), lignes);
    }

    /** Écarts non nuls constatés au compte des lignes : à la terminaison, ils deviennent des ajustements du journal. */
    public Map<DenreeId, BigDecimal> regularisations() {
        Map<DenreeId, BigDecimal> ecarts = new LinkedHashMap<>();
        lignes.forEach((denree, ligne) -> ligne.ecartConstate().map(Ecart::quantite).filter(ecart -> ecart.signum() != 0)
                .ifPresent(ecart -> ecarts.put(denree, ecart)));
        return ecarts;
    }

    public Optional<LigneComptage> ligne(DenreeId denree) {
        return Optional.ofNullable(lignes.get(denree));
    }

    public long comptees() {
        return lignes.values().stream().filter(LigneComptage::estComptee).count();
    }

    public long aConfirmer() {
        return lignes.values().stream().filter(LigneComptage::estAConfirmer).count();
    }

    private void exigerEnCours() {
        if (etat == EtatPrise.TERMINEE) {
            throw new PriseTerminee();
        }
    }
}
