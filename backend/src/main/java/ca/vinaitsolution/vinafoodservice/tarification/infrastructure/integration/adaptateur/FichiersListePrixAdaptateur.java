package ca.vinaitsolution.vinafoodservice.tarification.infrastructure.integration.adaptateur;

import ca.vinaitsolution.vinafoodservice.integration.application.port.LectureFichiersTabulaires;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.LigneFichierVue;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.FichiersListePrix;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.service.ControleListePrix;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ErreurLigne;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.LigneSaisie;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Couche anticorruption vers le port publié du module integration : un fichier CSV aux colonnes {@code code_produit} et
 * {@code prix}, validé en taille, encodage, en-tête et contenu ; une ligne illisible porte son erreur de lecture.
 */
@Component
public class FichiersListePrixAdaptateur implements FichiersListePrix {

    static final List<String> COLONNES = List.of(ControleListePrix.COLONNE_CODE, ControleListePrix.COLONNE_PRIX);

    private final LectureFichiersTabulaires fichiers;

    public FichiersListePrixAdaptateur(LectureFichiersTabulaires fichiers) {
        this.fichiers = fichiers;
    }

    @Override
    public List<LigneSaisie> lire(byte[] contenu) {
        return fichiers.lireCsv(contenu, COLONNES).stream().map(FichiersListePrixAdaptateur::saisie).toList();
    }

    static LigneSaisie saisie(LigneFichierVue ligne) {
        return new LigneSaisie(ligne.numero(), valeur(ligne, 0), valeur(ligne, 1),
                ligne.codeErreur().map(code -> new ErreurLigne(ligne.colonneFautive(), code)));
    }

    private static String valeur(LigneFichierVue ligne, int rang) {
        return rang < ligne.valeurs().size() ? ligne.valeurs().get(rang) : "";
    }
}
