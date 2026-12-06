import { ArrowLeft } from "lucide-react";

export function BackButton({ onClick, label = "Volver al mes", disabled = false }: {
  onClick: () => void;
  label?: string;
  disabled?: boolean;
}) {
  return <button type="button" className="plain back-button" onClick={onClick}
    aria-label={label} title={label} disabled={disabled}>
    <ArrowLeft aria-hidden="true" />
  </button>;
}
