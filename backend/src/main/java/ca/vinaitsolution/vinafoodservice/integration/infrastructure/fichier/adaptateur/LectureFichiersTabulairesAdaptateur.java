package ca.vinaitsolution.vinafoodservice.integration.infrastructure.fichier.adaptateur;

import ca.vinaitsolution.vinafoodservice.integration.application.port.LectureFichiersTabulaires;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.LigneFichierVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.service.LecteurCsv;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ErreurLecture;
import org.springframework.stereotype.Component;

import java.util.List;

/** Lecture CSV du domaine, publiée en vues : aucun type du domaine d'integration ne traverse la frontière du module. */
@Component
public class LectureFichiersTabulairesAdaptateur implements LectureFichiersTabulaires {

    @Override
    public List<LigneFichierVue> lireCsv(byte[] contenu, List<String> colonnes) {
        return LecteurCsv.lire(contenu, colonnes).lignes().stream().map(ligne -> new LigneFichierVue(ligne.numero(), ligne.valeurs(),
                ligne.erreur().map(ErreurLecture::code), ligne.erreur().flatMap(ErreurLecture::colonne))).toList();
    }
}
