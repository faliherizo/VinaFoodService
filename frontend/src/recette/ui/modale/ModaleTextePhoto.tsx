import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useModifierTextePhoto } from "../../application/cas-utilisation/usePhotos";
import type { Photo } from "../../domaine/modele/Photo";
import { AlerteEcriture } from "../composant/AlerteEcriture";

interface Proprietes {
  readonly recetteId: string;
  readonly photo: Photo;
  readonly onFermer: () => void;
}

/** Texte de remplacement d'une photographie, sur la version lue : une modification concurrente est annoncée (ADR 0040). */
export function ModaleTextePhoto({ recetteId, photo, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const modification = useModifierTextePhoto(recetteId);
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    modification.mutate({ photo, texteRemplacement: valeurDuChamp(new FormData(evenement.currentTarget), "texteRemplacement") },
      { onSuccess: onFermer });
  };
  return (
    <ModaleDialogue titre={t("recette.photos.texteTitre", { rang: photo.rang })} onFermer={onFermer}>
      {modification.isError && <AlerteEcriture erreur={modification.error} onRechargee={modification.reset} />}
      <form onSubmit={soumettre} noValidate>
        <ChampFormulaire libelle={t("recette.photos.texte")} aide={t("recette.photos.aideTexte")} nom="texteRemplacement"
          erreur={modification.error} valeurInitiale={photo.texteRemplacement} />
        <button type="submit" className="principal" disabled={modification.isPending}>{t("recette.photos.enregistrer")}</button>
      </form>
    </ModaleDialogue>
  );
}
