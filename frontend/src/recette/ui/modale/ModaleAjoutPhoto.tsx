import { useId, useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { useAjouterPhoto } from "../../application/cas-utilisation/usePhotos";
import { estTropLourde, PHOTO_REQUISE, PHOTO_TROP_LOURDE, TYPES_PHOTO } from "../../domaine/regle/photos";
import { AlerteEcriture } from "../composant/AlerteEcriture";

interface Proprietes {
  readonly recetteId: string;
  readonly onFermer: () => void;
}

/** Champ fichier : le refus constaté avant l'envoi (absent, trop lourd) prime sur celui du serveur (format, illisible…). */
function ChampFichierPhoto({ erreur, refusLocal }: { readonly erreur: unknown; readonly refusLocal: string | undefined }) {
  const { t } = useTranslation();
  const id = useId();
  const code = refusLocal ?? (erreur instanceof ErreurApi ? erreur.erreurDuChamp("photo") : undefined);
  return (
    <div className="champ">
      <label htmlFor={id}>{t("recette.photos.fichier")}</label>
      <p id={`${id}-aide`}>{t("recette.photos.aideFichier")}</p>
      <input id={id} name="photo" type="file" accept={TYPES_PHOTO} aria-invalid={code !== undefined}
        aria-describedby={code === undefined ? `${id}-aide` : `${id}-aide ${id}-erreur`} />
      {code !== undefined && <p id={`${id}-erreur`} className="erreur-champ">{t(`commun.erreur.${code}`)}</p>}
    </div>
  );
}

/** Fichier choisi, lu sur le champ lui-même ; `null` si aucun. */
function fichierDe(formulaire: HTMLFormElement): File | null {
  const champ = formulaire.elements.namedItem("photo") as HTMLInputElement;
  return champ.files?.item(0) ?? null;
}

/**
 * Ajout d'une photographie (EF-07) : fichier JPEG ou PNG d'au plus 5 Mio et texte de remplacement obligatoire. Un fichier absent ou
 * trop lourd n'est pas envoyé ; le serveur juge le reste (type lu dans les octets, dimensions, plafond de 10).
 */
export function ModaleAjoutPhoto({ recetteId, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const ajout = useAjouterPhoto(recetteId);
  const [refusLocal, setRefusLocal] = useState<string | undefined>(undefined);
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const fichier = fichierDe(evenement.currentTarget);
    const refus = fichier === null ? PHOTO_REQUISE : estTropLourde(fichier) ? PHOTO_TROP_LOURDE : undefined;
    setRefusLocal(refus);
    if (fichier === null || refus !== undefined) {
      ajout.reset();
      return;
    }
    ajout.mutate({ fichier, texteRemplacement: valeurDuChamp(new FormData(evenement.currentTarget), "texteRemplacement") },
      { onSuccess: onFermer });
  };
  return (
    <ModaleDialogue titre={t("recette.photos.ajoutTitre")} onFermer={onFermer}>
      {ajout.isError && <AlerteEcriture erreur={ajout.error} onRechargee={ajout.reset} />}
      <form onSubmit={soumettre} noValidate>
        <ChampFichierPhoto erreur={ajout.error} refusLocal={refusLocal} />
        <ChampFormulaire libelle={t("recette.photos.texte")} aide={t("recette.photos.aideTexte")} nom="texteRemplacement"
          erreur={ajout.error} />
        <button type="submit" className="principal" disabled={ajout.isPending}>{t("recette.photos.envoyer")}</button>
      </form>
    </ModaleDialogue>
  );
}
