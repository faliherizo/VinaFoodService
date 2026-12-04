package ca.vinaitsolution.vinafoodservice.tarification.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.LignePrixIntrouvable;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.EtatListe;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.Examen;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ListePrixId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.MotifRejet;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.SourcePrix;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.StatutLigne;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Liste de prix d'un fournisseur, entrée en vigueur à une date (VF-03, EF-09, ADR 0112). Une liste dont une ligne est en erreur est
 * rejetée entière et ne garde que ses lignes en erreur (le rapport) ; sinon ses lignes appliquées ajoutent leur prix et celles qui
 * varient trop attendent l'examen. Son état et ses compteurs se déduisent de ses lignes. Immuable : chaque examen rend la liste
 * suivante, sur la version lue (ADR 0040).
 */
public record ListePrix(Entete entete, int nombreLignes, List<LignePrix> lignes, Revision revision) {

    /** Identité, tenant, fournisseur, date d'entrée en vigueur, source, et qui l'a chargée quand. */
    public record Entete(ListePrixId id, LocataireId locataire, Provenance provenance, Chargement chargement) {

        public Entete {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(locataire, "locataire");
            Objects.requireNonNull(provenance, "provenance");
            Objects.requireNonNull(chargement, "chargement");
        }
    }

    /** Fournisseur, date d'entrée en vigueur et source. */
    public record Provenance(FournisseurId fournisseur, LocalDate enVigueurLe, SourcePrix source) {

        public Provenance {
            Objects.requireNonNull(fournisseur, "fournisseur");
            Objects.requireNonNull(enVigueurLe, "enVigueurLe");
            Objects.requireNonNull(source, "source");
        }
    }

    /** Auteur et instant du chargement. */
    public record Chargement(Acteur auteur, Instant le) {

        public Chargement {
            Objects.requireNonNull(auteur, "auteur");
            Objects.requireNonNull(le, "le");
        }
    }

    public ListePrix {
        Objects.requireNonNull(entete, "entete");
        lignes = List.copyOf(lignes);
        Objects.requireNonNull(revision, "revision");
    }

    /** Liste chargée, à la version 0 : rejetée entière (lignes en erreur seules) si une ligne est en erreur. */
    public static ListePrix charger(Entete entete, List<LignePrix> lignes) {
        boolean rejetee = lignes.stream().anyMatch(ligne -> ligne.statut() == StatutLigne.EN_ERREUR);
        List<LignePrix> retenues = rejetee ? lignes.stream().filter(ligne -> ligne.statut() == StatutLigne.EN_ERREUR).toList() : lignes;
        return new ListePrix(entete, lignes.size(), retenues, Revision.initiale(entete.chargement().auteur(), entete.chargement().le()));
    }

    /**
     * Examine la ligne {@code numero} : un examen sans motif l'accepte, avec motif la rejette.
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente si la version lue est dépassée
     * @throws LignePrixIntrouvable                                                                si aucune ligne n'a ce numéro
     */
    public ListePrix examiner(int numero, Optional<MotifRejet> motif, Modification modification) {
        Revision suivante = revision.succeder(modification);
        LignePrix ligne = ligne(numero).orElseThrow(LignePrixIntrouvable::new);
        LignePrix examinee = ligne.examiner(new Examen(modification.auteur(), modification.le(), motif));
        return new ListePrix(entete, nombreLignes, lignes.stream().map(l -> l.numero() == numero ? examinee : l).toList(), suivante);
    }

    public Optional<LignePrix> ligne(int numero) {
        return lignes.stream().filter(ligne -> ligne.numero() == numero).findFirst();
    }

    public EtatListe etat() {
        if (enErreur() > 0) {
            return EtatListe.REJETEE;
        }
        return enQuarantaine() > 0 ? EtatListe.EN_EXAMEN : EtatListe.APPLIQUEE;
    }

    public int enQuarantaine() {
        return compter(StatutLigne.EN_QUARANTAINE);
    }

    public int enErreur() {
        return compter(StatutLigne.EN_ERREUR);
    }

    private int compter(StatutLigne statut) {
        return (int) lignes.stream().filter(ligne -> ligne.statut() == statut).count();
    }
}
