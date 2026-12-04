import { useRelevesLicencesLocataire } from "../../application/cas-utilisation/useLecturesPlateforme";
import { SectionRelevesLicences } from "./SectionRelevesLicences";
import { useConsultationReleves } from "./useConsultationReleves";

/** Relevés des licences d'un tenant dans la fiche de la console (VF-32, CA-9), lus dans la portée de ce tenant. */
export function RelevesLicencesLocataire({ id }: { readonly id: string }) {
  const consultation = useConsultationReleves();
  const releves = useRelevesLicencesLocataire(id, consultation.criteres, consultation.page);
  return <SectionRelevesLicences consultation={consultation} releves={releves} />;
}
