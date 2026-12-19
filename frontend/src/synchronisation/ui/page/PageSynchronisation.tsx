import { useTranslation } from "react-i18next";
import { useEtatSynchronisation } from "../../application/cas-utilisation/useSynchronisation";
import { useFileSynchronisation } from "../../application/cas-utilisation/useFileSynchronisation";
import type { EtatSynchronisation } from "../../domaine/modele/Synchronisation";
import { enConflit, estExpire } from "../../domaine/regle/synchronisation";
import { CarteConflit } from "../composant/CarteConflit";
import { DonneesSite } from "../composant/DonneesSite";
import { FormulaireCompte } from "../composant/FormulaireCompte";
import { FormulaireCongelation } from "../composant/FormulaireCongelation";
import { FormulaireConstat } from "../composant/FormulaireConstat";
import { FormulaireLot } from "../composant/FormulaireLot";
import { FormulaireProduction } from "../composant/FormulaireProduction";
import { SaisiesSession } from "../composant/SaisiesSession";

function Conflits({ etat }: { readonly etat: EtatSynchronisation }) {
  const { t } = useTranslation();
  const conflits = enConflit(etat.operations);
  if (conflits.length === 0) return null;
  return (
    <section aria-labelledby="titre-conflits" className="section-conflits">
      <h2 id="titre-conflits">{t("synchronisation.conflit.titre", { count: conflits.length })}</h2>
      {conflits.map((operation, indice) => (
        <CarteConflit key={operation.id} operation={operation} paquet={etat.paquet} estPremiere={indice === 0} />
      ))}
    </section>
  );
}

function SaisieHorsLigne({ etat, estLectureSeule }: { readonly etat: EtatSynchronisation; readonly estLectureSeule: boolean }) {
  const { t } = useTranslation();
  if (etat.paquet === null) return null;
  return (
    <section aria-labelledby="titre-saisie">
      <h2 id="titre-saisie">{t("synchronisation.saisie.titre")}</h2>
      {estLectureSeule ? <p className="avertissement">{t("synchronisation.bandeau.expire")}</p> : (
        <div className="saisies-hors-ligne">
          <FormulaireConstat key={`constat-${etat.paquet.validite.telechargeLe}`} paquet={etat.paquet} />
          <FormulaireCompte key={`compte-${etat.paquet.validite.telechargeLe}`} prise={etat.paquet.prise} />
          <FormulaireProduction key={`production-${etat.paquet.validite.telechargeLe}`} journee={etat.paquet.production}
            lieux={etat.paquet.lieux} />
          <FormulaireCongelation key={`congelation-${etat.paquet.validite.telechargeLe}`} congelation={etat.paquet.congelation}
            lieux={etat.paquet.lieux} />
          <FormulaireLot key={`lot-${etat.paquet.validite.telechargeLe}`} denrees={etat.paquet.denreesLot} lieux={etat.paquet.lieux} />
        </div>
      )}
    </section>
  );
}

/**
 * Synchronisation de la tablette (VF-15 ; EF-38, EF-58, ENF-15 ; maquette 16) : conflits à résoudre en tête, saisies de la
 * session, données du site et saisie hors ligne des constats de réception, des comptes d'inventaire et, selon les permissions, des
 * registres de production, de congélation et des lots (VF-40). Données expirées : saisie
 * en lecture seule jusqu'au nouveau téléchargement.
 */
export function PageSynchronisation() {
  const { t } = useTranslation();
  const etat = useEtatSynchronisation();
  const file = useFileSynchronisation();
  const nomSite = (siteId: string) => (etat.paquet?.site.id === siteId ? etat.paquet.site.nom : siteId);
  return (
    <main>
      <h1>{t("synchronisation.titre")}</h1>
      <p>{t(etat.estEnLigne ? "synchronisation.reseau.enLigne" : "synchronisation.reseau.horsLigne")}</p>
      {etat.erreur !== null && <p role="alert" className="alerte-erreur">{t(`commun.erreur.${etat.erreur}`,
        { defaultValue: t("commun.erreur.commun.erreur-interne") })}</p>}
      <div className="colonnes-synchronisation">
        <Conflits etat={etat} />
        <section aria-labelledby="titre-saisies">
          <h2 id="titre-saisies">{t("synchronisation.saisies.titre")}</h2>
          <SaisiesSession operations={etat.operations} nomSite={nomSite} />
        </section>
      </div>
      <section aria-labelledby="titre-donnees">
        <h2 id="titre-donnees">{t("synchronisation.donnees.titre")}</h2>
        <DonneesSite paquet={etat.paquet} estEnLigne={etat.estEnLigne} />
      </section>
      <SaisieHorsLigne etat={etat} estLectureSeule={estExpire(etat.paquet, file.maintenant())} />
    </main>
  );
}
