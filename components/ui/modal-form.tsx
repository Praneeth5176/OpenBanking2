"use client";

type ModalFormProps = {
  open: boolean;
  title: string;
  description?: string;
  onClose: () => void;
  onSubmit?: (event: React.FormEvent<HTMLFormElement>) => void;
  submitLabel?: string;
  cancelLabel?: string;
  children: React.ReactNode;
};

export function ModalForm({
  open,
  title,
  description,
  onClose,
  onSubmit,
  submitLabel = "Save changes",
  cancelLabel = "Cancel",
  children
}: ModalFormProps) {
  if (!open) {
    return null;
  }

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-ink/35 px-4 backdrop-blur-sm dark:bg-black/50">
      <button
        type="button"
        className="absolute inset-0 cursor-default"
        onClick={onClose}
        aria-label="Close modal"
      />
      <div className="relative z-10 w-full max-w-2xl rounded-[28px] border border-white/60 bg-panel p-6 shadow-panel dark:border-white/10 dark:bg-[#14211c] sm:p-8">
        <div className="flex items-start justify-between gap-4">
          <div>
            <p className="text-xs uppercase tracking-[0.35em] text-accent">
              Form
            </p>
            <h3 className="mt-2 text-2xl font-semibold dark:text-mist">{title}</h3>
            {description ? (
              <p className="mt-3 text-sm leading-6 text-ink/65 dark:text-mist/65">{description}</p>
            ) : null}
          </div>
          <button
            type="button"
            className="rounded-full border border-line px-3 py-2 text-sm font-medium dark:border-white/10 dark:text-mist"
            onClick={onClose}
          >
            Close
          </button>
        </div>

        <form onSubmit={onSubmit} className="mt-6 space-y-6">
          <div className="space-y-4">{children}</div>
          <div className="flex flex-col-reverse gap-3 border-t border-line pt-5 dark:border-white/10 sm:flex-row sm:justify-end">
            <button
              type="button"
              className="rounded-2xl border border-line px-4 py-3 text-sm font-medium dark:border-white/10 dark:text-mist"
              onClick={onClose}
            >
              {cancelLabel}
            </button>
            <button
              type="submit"
              className="rounded-2xl bg-accent px-4 py-3 text-sm font-medium text-white"
            >
              {submitLabel}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
