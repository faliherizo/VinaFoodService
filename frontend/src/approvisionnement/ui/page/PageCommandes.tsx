import { useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useCommandes, useFournisseursDuSite, useSitesApprovisionnement } from "../../application/cas-utilisation/useCommandes";
import type { FiltresCommandes as Filtres } from "../../domaine/modele/Commande";
import { FiltresCommandes } from "../composant/FiltresCommandes";
import { TableauCommandes } from "../composant/TableauCommandes";
import { ModalePreparation } from "../modale/ModalePreparation";

const SANS_FILTRE: Filtres = { siteId: "", fournisseurId: "", statut: "" };

/** Commandes d'une page : chargement, erreur, liste vide, tableau et pagination. */
function ListeCommandes({ filtres }: { readonly filtres: Filtres }) {
  const { t } = useTranslation();
  const [page, setPage] = useState(1);
  const commandes = useCommandes(filtres, page);
  if (commandes.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (commandes.isError) return <AlerteErreur erreur={commandes.error} />;
  if (commandes.data.elements.length === 0) return <p>{t("approvisionnement.aucuneCommande")}</p>;
  return (
    <>
      <TableauCommandes commandes={commandes.data.elements} />
      <Pagination page={commandes.data.page} totalPages={commandes.data.totalPages} onChanger={setPage} />
    </>
  );
}

/** Commandes aux fournisseurs (VF-09, EF-36, EF-37 ; maquette 12) : liste filtrée et préparation depuis les besoins. */
export function PageCommandes({ peutEcrire }: { readonly peutEcrire: boolean }) {
  const { t } = useTranslation();
  const [filtres, setFiltres] = useState<Filtres>(SANS_FILTRE);
  const [prepare, setPrepare] = useState(false);
  const sites = useSitesApprovisionnement();
  const fournisseurs = useFournisseursDuSite(filtres.siteId, "");
  return (
    <main>
      <h1>{t("approvisionnement.titre")}</h1>
      <p>{t("approvisionnement.explication")}</p>
      {peutEcrire && (
        <div className="actions">
          <button type="button" className="principal" onClick={() => setPrepare(true)}>{t("approvisionnement.preparer")}</button>
        </div>
      )}
      {sites.isError && <AlerteErreur erreur={sites.error} />}
      <FiltresCommandes filtres={filtres} sites={sites.data ?? []} fournisseurs={fournisseurs.data ?? []} onChanger={setFiltres} />
      <ListeCommandes key={`${filtres.siteId}|${filtres.fournisseurId}|${filtres.statut}`} filtres={filtres} />
      {prepare && <ModalePreparation sites={sites.data ?? []} onFermer={() => setPrepare(false)} />}
    </main>
  );
}
