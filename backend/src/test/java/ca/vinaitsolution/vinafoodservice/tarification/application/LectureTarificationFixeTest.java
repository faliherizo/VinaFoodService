package ca.vinaitsolution.vinafoodservice.tarification.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.ContratLecture;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.tarification.doublure.FournisseursDesservantContrat;
import ca.vinaitsolution.vinafoodservice.tarification.doublure.TarificationFabrique;

import java.time.LocalDate;

/** Le double de lecture tient le même contrat de {@code fournisseursDesservant} que PostgreSQL (LSP). */
class LectureTarificationFixeTest implements FournisseursDesservantContrat {

    private final LectureTarificationFixe lecture = new LectureTarificationFixe(TarificationFabrique.locataire());

    @Override
    public ContratLecture contrats() {
        return lecture;
    }

    @Override
    public void inscrire(LocataireId locataire, FournisseurId fournisseur, LocalDate fin, SiteId site) {
        lecture.inscrire(locataire, fournisseur, fin, site);
    }
}
