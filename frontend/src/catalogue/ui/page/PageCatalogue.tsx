import { useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useDenrees, useReferences } from "../../application/cas-utilisation/useCatalogue";
import { AUCUN_FILTRE, type FiltresCatalogue, type References } from "../../domaine/modele/Denree";
import { FiltresDenrees } from "../composant/FiltresDenrees";
import { TableauDenrees } from "../composant/TableauDenrees";
import { ModaleNouvelleDenree } from "../modale/ModaleNouvelleDenree";

const AUCUNE_REFERENCE: References = { categories: [], unites: [], allergenes: [], fournisseurs: [] };

interface ProprietesListe {
  readonly filtres: FiltresCatalogue;
  readonly references: References;
  readonly onEffacer: () => void;
}

/** États de la liste : chargement, erreur, aucune denrée (avec « Effacer les filtres »), page ; le nombre de résultats est annoncé. */
function ListeDenrees({ filtres, references, onEffacer }: ProprietesListe) {
  const { t } = useTranslation();
  const [page, setPage] = useState(1);
  const denrees = useDenrees(filtres, page);
  const annonce = denrees.isSuccess ? t("catalogue.resultats", { count: denrees.data.total }) : t("commun.chargement");
  return (
    <>
      <p role="status" aria-live="polite">{denrees.isError ? "" : annonce}</p>
      {denrees.isError && <AlerteErreur erreur={denrees.error} />}
      {denrees.isSuccess && denrees.data.elements.length === 0 && (
        <div className="actions">
          <p>{t("catalogue.aucune")}</p>
          <button type="button" onClick={onEffacer}>{t("catalogue.filtres.effacer")}</button>
        </div>
      )}
      {denrees.isSuccess && denrees.data.elements.length > 0 && (
        <>
          <TableauDenrees denrees={denrees.data.elements} references={references} />
          <Pagination page={denrees.data.page} totalPages={denrees.data.totalPages} onChanger={setPage} />
        </>
      )}
    </>
  );
}

interface Proprietes {
  /** `catalogue.ecrire` : création d'une denrée proposée (le serveur refuse de toute façon). */
  readonly peutEcrire: boolean;
}

/** Catalogue des denrées du tenant (VF-02, EF-29) : filtres côté serveur, liste paginée, création d'une denrée. */
export function PageCatalogue({ peutEcrire }: Proprietes) {
  const { t } = useTranslation();
  const [filtres, setFiltres] = useState<FiltresCatalogue>(AUCUN_FILTRE);
  const [creation, setCreation] = useState(false);
  const references = useReferences().data ?? AUCUNE_REFERENCE;
  const cle = JSON.stringify(filtres);
  return (
    <main>
      <h1>{t("catalogue.titre")}</h1>
      <p>{t("catalogue.explication")}</p>
      {peutEcrire && (
        <div className="actions">
          <button type="button" onClick={() => setCreation(true)}>{t("catalogue.nouvelle")}</button>
        </div>
      )}
      <FiltresDenrees key={cle} filtres={filtres} categories={references.categories} allergenes={references.allergenes} onAppliquer={setFiltres} />
      <ListeDenrees key={`liste-${cle}`} filtres={filtres} references={references} onEffacer={() => setFiltres(AUCUN_FILTRE)} />
      {creation && <ModaleNouvelleDenree references={references} onFermer={() => setCreation(false)} />}
    </main>
  );
}
