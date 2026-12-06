import { useTranslation } from "react-i18next";
import { Link } from "react-router";
import type { PositionDenree, Reference } from "../../domaine/modele/Inventaire";
import { formaterJour, formaterPourcentage } from "../../domaine/regle/quantites";
import { useFormatMontant } from "./useFormatMontant";
import { useQuantiteAvecUnite } from "./useLibelles";

interface Proprietes {
  readonly positions: readonly PositionDenree[];
  readonly unites: readonly Reference[];
}

/** Dernière prise : quantité comptée et jour ; « Jamais comptée » sinon. */
function CelluleDernierePrise({ position, unites }: { readonly position: PositionDenree; readonly unites: readonly Reference[] }) {
  const { t, i18n } = useTranslation();
  const quantite = useQuantiteAvecUnite(unites);
  const comptage = position.dernierComptage;
  if (comptage === null) return <>{t("inventaire.positions.jamaisComptee")}</>;
  return <>{t("inventaire.positions.compteLe", { quantite: quantite(comptage.quantite, position.unitePrincipaleId),
    jour: formaterJour(comptage.le, i18n.language) })}</>;
}

/** Écart constaté à la dernière prise, signé, avec son pourcentage quand le théorique n'était pas nul. */
function CelluleEcart({ position, unites }: { readonly position: PositionDenree; readonly unites: readonly Reference[] }) {
  const { i18n } = useTranslation();
  const quantite = useQuantiteAvecUnite(unites);
  const comptage = position.dernierComptage;
  if (comptage === null) return <>—</>;
  const pourcentage = formaterPourcentage(comptage.ecartPourcentage, i18n.language);
  const ecart = quantite(comptage.ecart, position.unitePrincipaleId, true);
  return <>{pourcentage === null ? ecart : `${ecart} (${pourcentage})`}</>;
}

function Ligne({ position, unites }: { readonly position: PositionDenree; readonly unites: readonly Reference[] }) {
  const { t } = useTranslation();
  const montant = useFormatMontant();
  const quantite = useQuantiteAvecUnite(unites);
  return (
    <tr>
      <th scope="row"><Link to={`/approvisionnement/catalogue/${encodeURIComponent(position.denreeId)}`}>{position.nom}</Link></th>
      <td className="nombre" data-libelle={t("inventaire.positions.theorique")}>{quantite(position.theorique, position.unitePrincipaleId)}</td>
      <td data-libelle={t("inventaire.positions.dernierePrise")}><CelluleDernierePrise position={position} unites={unites} /></td>
      <td className="nombre" data-libelle={t("inventaire.positions.ecart")}><CelluleEcart position={position} unites={unites} /></td>
      <td className="nombre" data-libelle={t("inventaire.positions.valeur")}>{montant(position.valeur)}</td>
      <td className="nombre" data-libelle={t("inventaire.positions.coutMoyen")}>{montant(position.coutUnitaire)}</td>
      <td data-libelle={t("inventaire.positions.alerte")}>
        {position.alerte === null ? t("inventaire.positions.aucuneAlerte") : <strong>{t(`inventaire.alerte.${position.alerte}`)}</strong>}
      </td>
    </tr>
  );
}

/** Inventaire théorique par denrée (EF-33) et sa valeur (EF-31) ; empilé en cartes sous 36 rem (1.4.10). */
export function TableauPositions({ positions, unites }: Proprietes) {
  const { t } = useTranslation();
  return (
    <table className="tableau-empile tableau-inventaire">
      <caption>{t("inventaire.positions.legende")}</caption>
      <thead>
        <tr>
          <th scope="col">{t("inventaire.positions.denree")}</th>
          <th scope="col" className="nombre">{t("inventaire.positions.theorique")}</th>
          <th scope="col">{t("inventaire.positions.dernierePrise")}</th>
          <th scope="col" className="nombre">{t("inventaire.positions.ecart")}</th>
          <th scope="col" className="nombre">{t("inventaire.positions.valeur")}</th>
          <th scope="col" className="nombre">{t("inventaire.positions.coutMoyen")}</th>
          <th scope="col">{t("inventaire.positions.alerte")}</th>
        </tr>
      </thead>
      <tbody>{positions.map((position) => <Ligne key={position.denreeId} position={position} unites={unites} />)}</tbody>
    </table>
  );
}
