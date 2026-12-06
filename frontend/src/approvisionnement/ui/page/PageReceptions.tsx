import { useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useFournisseursDuSite, useSitesApprovisionnement } from "../../application/cas-utilisation/useCommandes";
import { useReceptions } from "../../application/cas-utilisation/useReceptions";
import type { FiltresReceptions as Filtres } from "../../domaine/modele/Reception";
import { FiltresReceptions } from "../composant/FiltresReceptions";
import { TableauReceptions } from "../composant/TableauReceptions";

const SANS_FILTRE: Filtres = { siteId: "", fournisseurId: "" };

/** Réceptions d'une page : chargement, erreur, liste vide, tableau et pagination. */
function ListeReceptions({ filtres }: { readonly filtres: Filtres }) {
  const { t } = useTranslation();
  const [page, setPage] = useState(1);
  const receptions = useReceptions(filtres, page);
  if (receptions.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (receptions.isError) return <AlerteErreur erreur={receptions.error} />;
  if (receptions.data.elements.length === 0) return <p>{t("approvisionnement.receptions.aucune")}</p>;
  return (
    <>
      <TableauReceptions receptions={receptions.data.elements} />
      <Pagination page={receptions.data.page} totalPages={receptions.data.totalPages} onChanger={setPage} />
    </>
  );
}

/** Réceptions des commandes (VF-10, EF-39 à EF-42 ; maquette 13) : commandes envoyées et état de leur réception. */
export function PageReceptions() {
  const { t } = useTranslation();
  const [filtres, setFiltres] = useState<Filtres>(SANS_FILTRE);
  const sites = useSitesApprovisionnement();
  const fournisseurs = useFournisseursDuSite(filtres.siteId, "");
  return (
    <main>
      <h1>{t("approvisionnement.receptions.titre")}</h1>
      <p>{t("approvisionnement.receptions.explication")}</p>
      {sites.isError && <AlerteErreur erreur={sites.error} />}
      <FiltresReceptions filtres={filtres} sites={sites.data ?? []} fournisseurs={fournisseurs.data ?? []} onChanger={setFiltres} />
      <ListeReceptions key={`${filtres.siteId}|${filtres.fournisseurId}`} filtres={filtres} />
    </main>
  );
}
