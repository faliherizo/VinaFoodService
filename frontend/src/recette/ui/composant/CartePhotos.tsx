import { useEffect, useId, useRef, useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useContenuPhoto, usePhotos } from "../../application/cas-utilisation/usePhotos";
import type { Photo } from "../../domaine/modele/Photo";
import { peutAjouterPhoto, positionBornee } from "../../domaine/regle/photos";

/** Commandes d'édition de l'album (recette.ecrire), dont les modales sont tenues par la page. */
export interface CommandesPhotos {
  readonly onAjouter: () => void;
  readonly onModifierTexte: (photo: Photo) => void;
  readonly onRetirer: (photo: Photo) => void;
}

interface Proprietes {
  readonly recetteId: string;
  /** `null` : album en lecture seule. */
  readonly commandes: CommandesPhotos | null;
}

/**
 * Image lue avec le jeton de la session, affichée par une adresse `blob:` locale posée sur l'élément et révoquée quand l'image
 * change ou disparaît ; ses dimensions réservent la place avant le chargement (aucun saut de mise en page).
 */
function ImagePhoto({ recetteId, photo }: { readonly recetteId: string; readonly photo: Photo }) {
  const { t } = useTranslation();
  const contenu = useContenuPhoto(recetteId, photo.id);
  const image = useRef<HTMLImageElement>(null);
  useEffect(() => {
    if (contenu.data === undefined || image.current === null) return undefined;
    const adresse = URL.createObjectURL(contenu.data);
    image.current.src = adresse;
    return () => { URL.revokeObjectURL(adresse); };
  }, [contenu.data]);
  if (contenu.isError) return <AlerteErreur erreur={contenu.error} />;
  if (contenu.isPending) return <p role="status" className="cadre-photo">{t("recette.photos.chargement")}</p>;
  return <img ref={image} className="image-recette" alt={photo.texteRemplacement} width={photo.largeur} height={photo.hauteur} />;
}

interface ProprietesNavigation {
  readonly position: number;
  readonly nombre: number;
  readonly onAller: (position: number) => void;
}

interface ProprietesBouton {
  readonly estInactif: boolean;
  readonly onActiver: () => void;
  readonly libelle: string;
}

/**
 * Bouton inactif par `aria-disabled` et non `disabled` : atteindre la première ou la dernière photo ne lui retire pas le focus,
 * qui retomberait sur la page (2.4.3) ; inactif, il ne fait rien.
 */
function BoutonNavigation({ estInactif, onActiver, libelle }: ProprietesBouton) {
  return (
    <button type="button" aria-disabled={estInactif} onClick={() => { if (!estInactif) onActiver(); }}>{libelle}</button>
  );
}

/** Navigation par boutons (maquette 06) : la position est écrite et annoncée, jamais portée par un indicateur graphique seul. */
function NavigationPhotos({ position, nombre, onAller }: ProprietesNavigation) {
  const { t } = useTranslation();
  return (
    <div className="actions navigation-photos" role="group" aria-label={t("recette.photos.navigation")}>
      <BoutonNavigation estInactif={position === 0} onActiver={() => { onAller(position - 1); }}
        libelle={t("recette.photos.precedente")} />
      <p aria-live="polite">{t("recette.photos.position", { position: position + 1, nombre })}</p>
      <BoutonNavigation estInactif={position === nombre - 1} onActiver={() => { onAller(position + 1); }}
        libelle={t("recette.photos.suivante")} />
    </div>
  );
}

interface ProprietesCommandes {
  readonly photos: readonly Photo[];
  readonly courante: Photo | undefined;
  readonly commandes: CommandesPhotos;
}

/** « Ajouter une photo » jusqu'au plafond, puis la raison de son absence ; texte et retrait de la photographie affichée. */
function BoutonsPhotos({ photos, courante, commandes }: ProprietesCommandes) {
  const { t } = useTranslation();
  const estPlein = !peutAjouterPhoto(photos);
  return (
    <>
      <div className="actions commandes-photos" role="group" aria-label={t("recette.photos.commandes")}>
        {!estPlein && <button type="button" onClick={commandes.onAjouter}>{t("recette.photos.ajouter")}</button>}
        {courante !== undefined && <button type="button" onClick={() => { commandes.onModifierTexte(courante); }}>
          {t("recette.photos.modifierTexte")}</button>}
        {courante !== undefined && <button type="button" className="destructeur" onClick={() => { commandes.onRetirer(courante); }}>
          {t("recette.photos.retirer")}</button>}
      </div>
      {estPlein && <p className="detail-ligne">{t("recette.photos.plafond", { maximum: photos.length })}</p>}
    </>
  );
}

/**
 * Position affichée : celle demandée, bornée à l'album ; un ajout montre la photographie ajoutée (la dernière). L'album précédent
 * est mémorisé pendant le rendu, sans effet, pour reconnaître l'ajout.
 */
function usePosition(photos: readonly Photo[]): readonly [number, (position: number) => void] {
  const [demandee, setDemandee] = useState(0);
  const [nombreVu, setNombreVu] = useState(photos.length);
  if (photos.length !== nombreVu) {
    setNombreVu(photos.length);
    if (photos.length > nombreVu) setDemandee(photos.length - 1);
  }
  return [positionBornee(demandee, photos.length), setDemandee];
}

/** Album chargé : photographie courante et sa navigation, ou le cadre « Aucune photo » ; commandes selon le droit. */
function Album({ recetteId, photos, commandes }: { readonly recetteId: string; readonly photos: readonly Photo[];
  readonly commandes: CommandesPhotos | null }) {
  const { t } = useTranslation();
  const [position, aller] = usePosition(photos);
  const courante = photos[position];
  return (
    <>
      {courante === undefined ? <p className="cadre-photo">{t("recette.photos.aucune")}</p> : (
        <figure className="photo-recette">
          <ImagePhoto key={courante.id} recetteId={recetteId} photo={courante} />
          <figcaption>{courante.texteRemplacement}</figcaption>
        </figure>
      )}
      {photos.length > 1 && <NavigationPhotos position={position} nombre={photos.length} onAller={aller} />}
      {commandes !== null && <BoutonsPhotos photos={photos} courante={courante} commandes={commandes} />}
    </>
  );
}

/**
 * Après un retrait, le bouton qui avait ouvert la modale peut avoir disparu (dernière photo) : le focus revient au titre de la
 * carte plutôt que de retomber sur la page (2.4.3).
 */
function useFocusApresRetrait(nombre: number | undefined) {
  const titre = useRef<HTMLHeadingElement>(null);
  const nombreVu = useRef(nombre);
  useEffect(() => {
    const precedent = nombreVu.current;
    nombreVu.current = nombre;
    if (precedent !== undefined && nombre !== undefined && nombre < precedent) titre.current?.focus();
  }, [nombre]);
  return titre;
}

/** Photographies de la présentation attendue (EF-07, VF-04b) : en tête de la colonne de droite, imprimées avec la fiche. */
export function CartePhotos({ recetteId, commandes }: Proprietes) {
  const { t } = useTranslation();
  const titre = useId();
  const photos = usePhotos(recetteId);
  const titreCarte = useFocusApresRetrait(photos.data?.length);
  return (
    <section aria-labelledby={titre} className="carte-photos">
      <h2 id={titre} ref={titreCarte} tabIndex={-1}>{t("recette.photos.titre")}</h2>
      {photos.isPending && <p role="status">{t("commun.chargement")}</p>}
      {photos.isError && <AlerteErreur erreur={photos.error} />}
      {photos.isSuccess && <Album recetteId={recetteId} photos={photos.data} commandes={commandes} />}
    </section>
  );
}
