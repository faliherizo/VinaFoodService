import { useTranslation } from "react-i18next";
import { Link } from "react-router";
import { formaterDateCivile } from "../../../commun/domaine/regle/formatsLocaux";
import type { ReceptionResume } from "../../domaine/modele/Reception";
import { useFormatMontant } from "./useFormatMontant";

function LigneTableau({ reception }: { readonly reception: ReceptionResume }) {
  const { t, i18n } = useTranslation();
  const montant = useFormatMontant();
  const commande = reception.commande;
  return (
    <tr>
      <th scope="row">
        <Link to={`/approvisionnement/receptions/${encodeURIComponent(commande.id)}`}>{commande.numero}</Link>
      </th>
      <td data-libelle={t("approvisionnement.colonne.fournisseur")}>{commande.fournisseur || t("approvisionnement.inconnu")}</td>
      <td data-libelle={t("approvisionnement.colonne.site")}>{commande.site || t("approvisionnement.inconnu")}</td>
      <td data-libelle={t("approvisionnement.colonne.livraison")}>{formaterDateCivile(commande.livraisonLe, i18n.language)}</td>
      <td className="nombre" data-libelle={t("approvisionnement.colonne.montant")}>{montant(commande.montant)}</td>
      <td data-libelle={t("approvisionnement.receptions.colonneReception")}>
        <span className="pastille">{t(`approvisionnement.receptions.etat.${reception.etat}`)}</span></td>
    </tr>
  );
}

/** Commandes envoyées de la page ; sous 36 rem, chaque ligne devient une carte libellée (1.4.10). */
export function TableauReceptions({ receptions }: { readonly receptions: readonly ReceptionResume[] }) {
  const { t } = useTranslation();
  return (
    <table className="tableau-empile tableau-commandes">
      <caption>{t("approvisionnement.receptions.legende")}</caption>
      <thead>
        <tr>
          <th scope="col">{t("approvisionnement.colonne.numero")}</th>
          <th scope="col">{t("approvisionnement.colonne.fournisseur")}</th>
          <th scope="col">{t("approvisionnement.colonne.site")}</th>
          <th scope="col">{t("approvisionnement.colonne.livraison")}</th>
          <th scope="col" className="nombre">{t("approvisionnement.colonne.montant")}</th>
          <th scope="col">{t("approvisionnement.receptions.colonneReception")}</th>
        </tr>
      </thead>
      <tbody>{receptions.map((reception) => <LigneTableau key={reception.commande.id} reception={reception} />)}</tbody>
    </table>
  );
}
