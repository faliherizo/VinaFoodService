package ca.vinaitsolution.vinafoodservice.organisation.domaine.port;

import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.Unite;

public interface UniteRepository {

    /** @throws ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.CodeDejaUtilise si le code est pris dans l'installation */
    void ajouter(Unite unite);
}
