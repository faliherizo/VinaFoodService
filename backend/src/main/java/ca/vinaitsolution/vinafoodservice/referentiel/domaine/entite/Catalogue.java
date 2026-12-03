package ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CatalogueId;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CodeCatalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CodeValeur;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.Disponibilite;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.Libelles;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.PeriodeEffet;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.ValeurCatalogueId;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Liste de valeurs administrée par le tenant (ADR 0005) : aucune n'est définie par le logiciel. Ses valeurs sont des agrégats
 * distincts, créés par {@link #ajouterValeur} (un ajout ne charge pas toute la liste). Son code ne change jamais (il désigne le
 * catalogue dans les correspondances) ; ses libellés se modifient (MT-04 bis), sur la version lue seulement (EF-03, ADR 0040).
 */
public record Catalogue(CatalogueId id, LocataireId locataire, CodeCatalogue code, Libelles libelles, Revision revision) {

    public Catalogue {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(libelles, "libelles");
        Objects.requireNonNull(revision, "revision");
    }

    public ValeurCatalogue ajouterValeur(ValeurCatalogueId valeur, CodeValeur codeValeur,
                                         ValeurCatalogue.Presentation presentation, LocalDate effetDu) {
        return new ValeurCatalogue(new ValeurCatalogue.Identite(valeur, locataire, id, codeValeur), presentation,
                PeriodeEffet.ouverteLe(effetDu), Disponibilite.PROPOSEE);
    }

    /**
     * Le même catalogue, même identifiant et même code, avec ces libellés, dans la version suivante.
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente si la modification a été préparée sur
     *                                                                                    une version dépassée
     */
    public Catalogue renommer(Libelles nouveaux, Modification modification) {
        return new Catalogue(id, locataire, code, nouveaux, revision.succeder(modification));
    }
}
