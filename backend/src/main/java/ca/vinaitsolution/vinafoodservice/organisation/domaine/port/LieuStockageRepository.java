package ca.vinaitsolution.vinafoodservice.organisation.domaine.port;

import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.LieuStockage;

public interface LieuStockageRepository {

    /** @throws ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.CodeDejaUtilise si le code est pris dans le site */
    void ajouter(LieuStockage lieu);
}
