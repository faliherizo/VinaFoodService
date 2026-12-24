import { useState } from "react";
import { useTranslation } from "react-i18next";
import { useSearchParams } from "react-router";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useCoutsBottin } from "../../application/cas-utilisation/useCoutRecette";
import { useBottin, useReferences } from "../../application/cas-utilisation/useRecette";
import { AUCUNE_REFERENCE, AUCUN_FILTRE, type FiltresBottin, type RecetteResume, type References } from "../../domaine/modele/Recette";
import { coutsParRecette } from "../../domaine/regle/couts";
import { filtresDeParametres, parametresDeFiltres } from "../../domaine/regle/filtres";
import type { CoutsPage } from "../composant/CellulesCout";
import { ChoixSiteCout } from "../composant/ChoixSiteCout";
import { FiltresRecettes } from "../composant/FiltresRecettes";
import { TableauRecettes } from "../composant/TableauRecettes";
import { useSiteCout } from "../composant/useSiteCout";
import { ModaleNouvelleRecette } from "../modale/ModaleNouvelleRecette";

interface ProprietesListe {
  readonly filtres: FiltresBottin;
  readonly references: References;
  /** Site des coûts ; vide : aucune colonne de coût, aucune lecture du coût. */
  readonly siteId: string;
  readonly onEffacer: () => void;
}

/** Coûts de la page au site, en une lecture groupée (VF-88, ENF-12) ; `null` sans site. */
function useCoutsPage(siteId: string, recettes: readonly RecetteResume[] | undefined): { readonly couts: CoutsPage | null;
  readonly erreur: Error | null } {
  const lecture = useCoutsBottin(siteId, (recettes ?? []).map((recette) => recette.id));
  if (siteId === "") return { couts: null, erreur: null };
  return { couts: { siteId, enCours: lecture.isPending, parRecette: lecture.isSuccess ? coutsParRecette(lecture.data) : null },
    erreur: lecture.error };
}

/** États de la liste : chargement, erreur, aucune recette (avec « Effacer les filtres »), page ; le nombre de mets est annoncé. */
function ListeRecettes({ filtres, references, siteId, onEffacer }: ProprietesListe) {
  const { t } = useTranslation();
  const [page, setPage] = useState(1);
  const recettes = useBottin(filtres, page);
  const { couts, erreur } = useCoutsPage(siteId, recettes.data?.elements);
  const annonce = recettes.isSuccess ? t("recette.resultats", { count: recettes.data.total }) : t("commun.chargement");
  return (
    <>
      <p role="status" aria-live="polite">{recettes.isError ? "" : annonce}</p>
      {recettes.isError && <AlerteErreur erreur={recettes.error} />}
      {recettes.isSuccess && recettes.data.elements.length === 0 && (
        <div className="actions">
          <p>{t("recette.aucune")}</p>
          <button type="button" onClick={onEffacer}>{t("recette.filtres.effacer")}</button>
        </div>
      )}
      {recettes.isSuccess && recettes.data.elements.length > 0 && (
        <>
          {erreur !== null && <AlerteErreur erreur={erreur} />}
          <TableauRecettes recettes={recettes.data.elements} references={references} couts={couts} />
          <Pagination page={recettes.data.page} totalPages={recettes.data.totalPages} onChanger={setPage} />
        </>
      )}
    </>
  );
}

interface Proprietes {
  /** `recette.ecrire` : création d'une recette proposée (le serveur refuse de toute façon). */
  readonly peutEcrire: boolean;
  /** `cout.lire` : site des coûts et colonnes du coût (VF-88) ; sans elle, rien n'est demandé au coût. */
  readonly peutLireCouts: boolean;
}

/**
 * Bottin de recettes du tenant (VF-04, CA-11, CA-17 ; EF-01) : filtres lus dans l'adresse (un lien peut ouvrir le bottin filtré),
 * liste paginée par le serveur, création d'une recette ; coût par portion et intervalle au site choisi (VF-88, EF-08).
 */
export function PageBottinRecettes({ peutEcrire, peutLireCouts }: Proprietes) {
  const { t } = useTranslation();
  const [parametres, setParametres] = useSearchParams();
  const [siteChoisi, choisirSite] = useSiteCout();
  const siteId = peutLireCouts ? siteChoisi : "";
  const [creation, setCreation] = useState(false);
  const lues = useReferences();
  const references = lues.data ?? AUCUNE_REFERENCE;
  const filtres = filtresDeParametres((cle) => parametres.get(cle));
  const appliquer = (nouveaux: FiltresBottin) => { setParametres({ ...parametresDeFiltres(nouveaux), ...(siteId === "" ? {} : { site: siteId }) }); };
  const cle = JSON.stringify(filtres);
  return (
    <main>
      <h1>{t("recette.titre")}</h1>
      <p>{t("recette.explication")}</p>
      {peutEcrire && (
        <div className="actions">
          <button type="button" className="principal" onClick={() => setCreation(true)}>{t("recette.nouvelle")}</button>
        </div>
      )}
      {/* Remontés à la lecture des références : une liste ne présélectionne un filtre de l'adresse qu'une fois ses options connues. */}
      <FiltresRecettes key={`${cle}-${String(lues.isSuccess)}`} filtres={filtres} references={references} onAppliquer={appliquer} />
      {peutLireCouts && <ChoixSiteCout siteId={siteId} onChoisir={choisirSite} />}
      <ListeRecettes key={`liste-${cle}`} filtres={filtres} references={references} siteId={siteId}
        onEffacer={() => appliquer(AUCUN_FILTRE)} />
      {creation && <ModaleNouvelleRecette references={references} onFermer={() => setCreation(false)} />}
    </main>
  );
}
