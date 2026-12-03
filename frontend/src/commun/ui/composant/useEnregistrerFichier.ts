import { useCallback } from "react";
import type { FichierTelecharge } from "../../domaine/modele/FichierTelecharge";

/** Remet un fichier produit par l'API au navigateur, qui l'enregistre sous le nom proposé par le serveur. */
export function useEnregistrerFichier(): (fichier: FichierTelecharge) => void {
  return useCallback((fichier: FichierTelecharge) => {
    const adresse = URL.createObjectURL(fichier.contenu);
    const lien = document.createElement("a");
    lien.href = adresse;
    lien.download = fichier.nom;
    lien.click();
    URL.revokeObjectURL(adresse);
  }, []);
}
