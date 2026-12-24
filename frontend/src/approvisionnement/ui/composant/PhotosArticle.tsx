import { useEffect, useId, useRef, useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useActionReception, usePhotoConstat } from "../../application/cas-utilisation/useReceptions";
import type { ArticleReception, PhotoConstat } from "../../domaine/modele/Reception";
import { refusPhoto, TYPES_PHOTO_CONSTAT } from "../../domaine/regle/receptions";

interface Proprietes {
  readonly commandeId: string;
  readonly article: ArticleReception;
  /** Vrai : le dernier constat est non conforme, la réception est en cours, le plafond n'est pas atteint, et la personne reçoit. */
  readonly peutJoindre: boolean;
  readonly onJointe: () => void;
}

/**
 * Photo lue avec le jeton, affichée par une adresse `blob:` locale posée sur l'élément et révoquée quand elle change ou disparaît ;
 * son texte de remplacement la situe (« Photo 1 de la non-conformité de … »).
 */
function VignettePhoto({ commandeId, photo, texte }: { readonly commandeId: string; readonly photo: PhotoConstat; readonly texte: string }) {
  const { t } = useTranslation();
  const contenu = usePhotoConstat(commandeId, photo.id);
  const image = useRef<HTMLImageElement>(null);
  useEffect(() => {
    if (contenu.data === undefined || image.current === null) return undefined;
    const adresse = URL.createObjectURL(contenu.data);
    image.current.src = adresse;
    return () => { URL.revokeObjectURL(adresse); };
  }, [contenu.data]);
  if (contenu.isError) return <AlerteErreur erreur={contenu.error} />;
  if (contenu.isPending) return <p role="status">{t("commun.chargement")}</p>;
  return <img ref={image} className="vignette-constat" alt={texte} />;
}

/** Fichier choisi, lu sur le champ lui-même ; `null` si aucun. */
function fichierDe(formulaire: HTMLFormElement): File | null {
  const champ = formulaire.elements.namedItem("photo") as HTMLInputElement;
  return champ.files?.item(0) ?? null;
}

/** Dépôt d'une photo : un fichier absent ou trop lourd n'est pas envoyé ; le serveur juge le reste (type lu dans les octets, structure). */
function FormulairePhoto({ commandeId, article, onJointe }: Omit<Proprietes, "peutJoindre">) {
  const { t } = useTranslation();
  const id = useId();
  const action = useActionReception(commandeId);
  const [refusLocal, setRefusLocal] = useState<string | undefined>(undefined);
  const erreur = action.error;
  const code = refusLocal ?? (erreur instanceof ErreurApi ? erreur.erreurDuChamp("photo") : undefined);
  const envoyer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const formulaire = evenement.currentTarget;
    const fichier = fichierDe(formulaire);
    const refus = refusPhoto(fichier);
    setRefusLocal(refus);
    if (fichier === null || refus !== undefined) {
      action.reset();
      return;
    }
    action.mutate({ nature: "photo", denreeId: article.denreeId, fichier }, { onSuccess: () => { formulaire.reset(); onJointe(); } });
  };
  return (
    <form onSubmit={envoyer} noValidate className="formulaire-photo">
      <div className="champ">
        <label htmlFor={id}>{t("approvisionnement.reception.photo.fichier", { denree: article.denree })}</label>
        <p id={`${id}-aide`}>{t("approvisionnement.reception.photo.aide")}</p>
        <input id={id} name="photo" type="file" accept={TYPES_PHOTO_CONSTAT} capture="environment" aria-invalid={code !== undefined}
          aria-describedby={code === undefined ? `${id}-aide` : `${id}-aide ${id}-erreur`} />
        {code !== undefined && <p id={`${id}-erreur`} className="erreur-champ">{t(`commun.erreur.${code}`)}</p>}
      </div>
      {erreur !== null && code === undefined && <AlerteErreur erreur={erreur} />}
      <div className="actions">
        <button type="submit" disabled={action.isPending}>{t("approvisionnement.reception.photo.joindre")}</button>
      </div>
    </form>
  );
}

/** Photos de la non-conformité d'un article (VF-91, EF-39) : vignettes, puis dépôt d'une photo tant que c'est permis. */
export function PhotosArticle({ commandeId, article, peutJoindre, onJointe }: Proprietes) {
  const { t } = useTranslation();
  if (article.photos.length === 0 && !peutJoindre) return null;
  return (
    <section className="photos-constat" aria-label={t("approvisionnement.reception.photo.titre", { denree: article.denree })}>
      {article.photos.length > 0 && (
        <ul className="vignettes-constat">
          {article.photos.map((photo, position) => (
            <li key={photo.id}>
              <VignettePhoto commandeId={commandeId} photo={photo}
                texte={t("approvisionnement.reception.photo.texte", { rang: position + 1, denree: article.denree })} />
            </li>))}
        </ul>)}
      {peutJoindre && <FormulairePhoto commandeId={commandeId} article={article} onJointe={onJointe} />}
    </section>
  );
}
