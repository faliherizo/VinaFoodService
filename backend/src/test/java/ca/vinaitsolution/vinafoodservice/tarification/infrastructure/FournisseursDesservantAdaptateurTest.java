package ca.vinaitsolution.vinafoodservice.tarification.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.ContratLecture;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.tarification.doublure.FournisseursDesservantContrat;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.util.UUID;

/** Contrat de {@code fournisseursDesservant} contre PostgreSQL (VF-03b, CA-8) : contrats et sites inscrits par le propriétaire. */
class FournisseursDesservantAdaptateurTest extends IntegrationPostgres implements FournisseursDesservantContrat {

    @Autowired
    private ContratLecture contrats;

    @Override
    public ContratLecture contrats() {
        return contrats;
    }

    @Override
    public void inscrire(LocataireId locataire, FournisseurId fournisseur, LocalDate fin, SiteId site) {
        UUID id = UUID.randomUUID();
        proprietaire().sql("INSERT INTO tarification.contrat (locataire_id, id, fournisseur_id, numero, debut, fin, cree_par, cree_le, "
                        + "modifie_par, modifie_le) VALUES (:l, :id, :f, :n, DATE '2020-01-01', :fin, 'essai', now(), 'essai', now())")
                .param("l", locataire.valeur()).param("id", id).param("f", fournisseur.valeur()).param("n", "C-" + id.toString().substring(0, 8).toUpperCase())
                .param("fin", fin).update();
        proprietaire().sql("INSERT INTO tarification.site_contrat (locataire_id, contrat_id, site_id) VALUES (:l, :id, :s)")
                .param("l", locataire.valeur()).param("id", id).param("s", site.valeur()).update();
    }
}
