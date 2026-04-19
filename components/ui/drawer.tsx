"use client";

type DrawerProps = {
  open: boolean;
  title: string;
  description?: string;
  onClose: () => void;
  children: React.ReactNode;
};

export function Drawer({
  open,
  title,
  description,
  onClose,
  children
}: DrawerProps) {
  return (
    <>
      {open ? (
        <button
          type="button"
          className="fixed inset-0 z-40 bg-ink/20 backdrop-blur-sm dark:bg-black/50"
          onClick={onClose}
          aria-label="Close drawer overlay"
        />
      ) : null}
      <aside
        className={[
          "fixed inset-y-0 right-0 z-50 flex w-full max-w-xl flex-col border-l border-line bg-panel shadow-panel transition-transform duration-200 dark:border-white/10 dark:bg-[#14211c]",
          open ? "translate-x-0" : "translate-x-full"
        ].join(" ")}
        aria-hidden={!open}
      >
        <div className="flex items-start justify-between gap-4 border-b border-line px-6 py-5 dark:border-white/10">
          <div>
            <p className="text-xs uppercase tracking-[0.35em] text-accent">
              Details
            </p>
            <h3 className="mt-2 text-2xl font-semibold dark:text-mist">{title}</h3>
            {description ? (
              <p className="mt-2 text-sm leading-6 text-ink/65 dark:text-mist/65">{description}</p>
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
        <div className="flex-1 overflow-y-auto px-6 py-6">{children}</div>
      </aside>
    </>
  );
}
