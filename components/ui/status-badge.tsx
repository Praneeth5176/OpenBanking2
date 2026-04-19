type Status =
  | "ACTIVE"
  | "CANCELLED"
  | "CREATED"
  | "EXPIRED"
  | "FAILED"
  | "INITIATED"
  | "PROCESSING"
  | "REVOKED"
  | "SUCCESS"
  | "PENDING"
  | "INACTIVE"
  | "WARNING"
  | "DRAFT";

type StatusBadgeProps = {
  status: Status | string;
};

const statusMap: Record<string, string> = {
  ACTIVE: "bg-emerald-100 text-emerald-700 ring-emerald-200",
  CANCELLED: "bg-slate-100 text-slate-600 ring-slate-200",
  CREATED: "bg-sky-100 text-sky-700 ring-sky-200",
  EXPIRED: "bg-slate-100 text-slate-600 ring-slate-200",
  SUCCESS: "bg-emerald-100 text-emerald-700 ring-emerald-200",
  FAILED: "bg-rose-100 text-rose-700 ring-rose-200",
  INITIATED: "bg-indigo-100 text-indigo-700 ring-indigo-200",
  PROCESSING: "bg-amber-100 text-amber-700 ring-amber-200",
  REVOKED: "bg-rose-100 text-rose-700 ring-rose-200",
  WARNING: "bg-amber-100 text-amber-700 ring-amber-200",
  PENDING: "bg-sky-100 text-sky-700 ring-sky-200",
  INACTIVE: "bg-slate-100 text-slate-600 ring-slate-200",
  DRAFT: "bg-violet-100 text-violet-700 ring-violet-200"
};

export function StatusBadge({ status }: StatusBadgeProps) {
  const normalizedStatus = status.toUpperCase();
  const tone = statusMap[normalizedStatus] ?? statusMap.INACTIVE;

  return (
    <span
      className={[
        "inline-flex rounded-full px-2.5 py-1 text-xs font-semibold ring-1 ring-inset",
        tone
      ].join(" ")}
    >
      {normalizedStatus}
    </span>
  );
}
