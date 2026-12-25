import { useTranslation } from "react-i18next";
import { Link } from "react-router";
import { formaterDateCivile, formaterNombre } from "../../../commun/domaine/regle/formatsLocaux";
import type { CommandeResume } from "../../domaine/modele/Commande";
import { useFormatMontant } from "./useFormatMontant";

function LigneTableau({ commande }: { readonly commande: CommandeResume }) {
  const { t, i18n } = useTranslation();
  const montant = useFormatMontant();
  return (
    <tr>
      <th scope="row">
        <Link to={`/approvisionnement/commandes/${encodeURIComponent(commande.id)}`}>{commande.numero}</Link>
      </th>
      <td data-libelle={t("approvisionnement.colonne.fournisseur")}>{commande.fournisseur || t("approvisionnement.inconnu")}</td>
      <td data-libelle={t("approvisionnement.colonne.site")}>{commande.site || t("approvisionnement.inconnu")}</td>
      <td data-libelle={t("approvisionnement.colonne.livraison")}>{formaterDateCivile(commande.livraisonLe, i18n.language)}</td>
      <td className="nombre" data-libelle={t("approvisionnement.colonne.lignes")}>{formaterNombre(commande.lignes, i18n.language)}</td>
      <td className="nombre" data-libelle={t("approvisionnement.colonne.montant")}>{montant(commande.montant)}</td>
      <td data-libelle={t("approvisionnement.colonne.etat")}><span className="pastille">{t(`approvisionnement.statut.${commande.statut}`)}</span></td>
    </tr>
  );
}

/** Commandes de la page ; sous 36 rem, chaque ligne devient une carte où chaque valeur est précédée de son libellé (1.4.10). */
export function TableauCommandes({ commandes }: { readonly commandes: readonly CommandeResume[] }) {
  const { t } = useTranslation();
  return (
    <table className="tableau-empile tableau-commandes">
      <caption>{t("approvisionnement.legende")}</caption>
      <thead>
        <tr>
          <th scope="col">{t("approvisionnement.colonne.numero")}</th>
          <th scope="col">{t("approvisionnement.colonne.fournisseur")}</th>
          <th scope="col">{t("approvisionnement.colonne.site")}</th>
          <th scope="col">{t("approvisionnement.colonne.livraison")}</th>
          <th scope="col" className="nombre">{t("approvisionnement.colonne.lignes")}</th>
          <th scope="col" className="nombre">{t("approvisionnement.colonne.montant")}</th>
          <th scope="col">{t("approvisionnement.colonne.etat")}</th>
        </tr>
      </thead>
      <tbody>{commandes.map((commande) => <LigneTableau key={commande.id} commande={commande} />)}</tbody>
    </table>
  );
}
