import { useTranslation } from "react-i18next";
import type { LigneControlee } from "../../domaine/modele/ControlePrix";
import { aUnEcartDeQuantite, suiteDe } from "../../domaine/regle/controlePrix";
import { EcartSigne } from "./EcartSigne";
import { useEcritureEcart, useFormatDevise, useFormatNombre } from "./useFormatsControle";

interface Proprietes {
  readonly lignes: readonly LigneControlee[];
  /** Présente : une ligne en écart sans demande propose « Demander un crédit » ou « Demander une charge ». */
  readonly onDemander?: (ligne: LigneControlee) => void;
}

/** Prix convenu et sa source (contrat ou liste de prix) ; sans prix : un tiret lu « aucun prix convenu ». */
function Convenu({ ligne }: { readonly ligne: LigneControlee }) {
  const { t } = useTranslation();
  const devise = useFormatDevise();
  if (ligne.prixConvenu === null || ligne.sourcePrix === null) return <>{t("controlePrix.aucunPrix")}</>;
  return (
    <span>
      <span className="valeur-principale">{devise(ligne.prixConvenu, ligne.devise)}</span>
      <span className="precision">{t(`controlePrix.source.${ligne.sourcePrix}`)}</span>
    </span>
  );
}

/** Quantité facturée ; un écart de quantité ajoute « Livré 20, facturé 40 ». */
function Quantite({ ligne }: { readonly ligne: LigneControlee }) {
  const { t } = useTranslation();
  const nombre = useFormatNombre();
  if (ligne.quantiteRecue === null || !aUnEcartDeQuantite(ligne)) return <>{nombre(ligne.quantiteFacturee)}</>;
  return <>{t("controlePrix.ecartQuantite", { livree: nombre(ligne.quantiteRecue), facturee: nombre(ligne.quantiteFacturee) })}</>;
}

/** Colonne « Suite » : un bouton nommé avec la facture et l'article, la demande qui porte la ligne, ou son statut. */
function Suite({ ligne, onDemander }: { readonly ligne: LigneControlee; readonly onDemander: Proprietes["onDemander"] }) {
  const { t } = useTranslation();
  const suite = suiteDe(ligne, onDemander !== undefined);
  if (suite.type === "demander") {
    return (
      <button type="button" onClick={() => onDemander?.(ligne)}>
        {t(`controlePrix.demander.${suite.nature}`)}{" "}
        <span className="visuellement-masque">{t("controlePrix.pour", { facture: ligne.factureNumero, article: ligne.designation })}</span>
      </button>
    );
  }
  if (suite.type === "demande") {
    return <>{t("controlePrix.demandeDeLigne", { numero: suite.demande.numero, etat: t(`controlePrix.etat.${suite.demande.etat}`) })}</>;
  }
  return <>{t(`controlePrix.statut.${suite.statut}`)}</>;
}

/** Lignes de facture contrôlées ; à 390 px, chaque ligne devient une carte où l'en-tête de colonne précède chaque valeur. */
export function TableauLignesControlees({ lignes, onDemander }: Proprietes) {
  const { t } = useTranslation();
  const devise = useFormatDevise();
  const ecart = useEcritureEcart();
  const colonnes = { facture: t("controlePrix.colonne.facture"), fournisseur: t("controlePrix.colonne.fournisseur"),
    article: t("controlePrix.colonne.article"), convenu: t("controlePrix.colonne.convenu"), facture_: t("controlePrix.colonne.facturePrix"),
    quantite: t("controlePrix.colonne.quantite"), ecart: t("controlePrix.colonne.ecart"), suite: t("controlePrix.colonne.suite") };
  return (
    <table className="tableau-controle">
      <thead>
        <tr>{Object.entries(colonnes).map(([cle, libelle]) => <th key={cle} scope="col">{libelle}</th>)}</tr>
      </thead>
      <tbody>
        {lignes.map((ligne) => (
          <tr key={`${ligne.factureId}-${ligne.denreeId}`}>
            <th scope="row" data-libelle={colonnes.facture}>{ligne.factureNumero}</th>
            <td data-libelle={colonnes.fournisseur}>{ligne.fournisseurNom}</td>
            <td data-libelle={colonnes.article}>{ligne.designation}</td>
            <td data-libelle={colonnes.convenu} className="montant"><Convenu ligne={ligne} /></td>
            <td data-libelle={colonnes.facture_} className="montant">{devise(ligne.prixFacture, ligne.devise)}</td>
            <td data-libelle={colonnes.quantite}><Quantite ligne={ligne} /></td>
            <td data-libelle={colonnes.ecart} className="montant"><EcartSigne ecriture={ecart(ligne.ecart, ligne.devise)} /></td>
            <td data-libelle={colonnes.suite}><Suite ligne={ligne} onDemander={onDemander} /></td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}
