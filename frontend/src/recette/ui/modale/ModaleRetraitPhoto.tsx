import { useTranslation } from "react-i18next";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useRetirerPhoto } from "../../application/cas-utilisation/usePhotos";
import type { Photo } from "../../domaine/modele/Photo";
import { AlerteEcriture } from "../composant/AlerteEcriture";

interface Proprietes {
  readonly recetteId: string;
  readonly photo: Photo;
  readonly onFermer: () => void;
}

/** Retrait confirmé d'une photographie : il est définitif, la photographie est nommée par son texte. */
export function ModaleRetraitPhoto({ recetteId, photo, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const retrait = useRetirerPhoto(recetteId);
  return (
    <ModaleDialogue titre={t("recette.photos.retraitTitre")} onFermer={onFermer}>
      {retrait.isError && <AlerteEcriture erreur={retrait.error} onRechargee={retrait.reset} />}
      <p>{t("recette.photos.retraitConfirmation", { texte: photo.texteRemplacement })}</p>
      <button type="button" className="destructeur" disabled={retrait.isPending}
        onClick={() => { retrait.mutate(photo, { onSuccess: onFermer }); }}>{t("recette.photos.confirmerRetrait")}</button>
    </ModaleDialogue>
  );
}
