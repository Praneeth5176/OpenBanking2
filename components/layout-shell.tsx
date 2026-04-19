"use client";

import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { useEffect, useState } from "react";
import { useAuth } from "@/components/auth-provider";

const navigation = [
  { href: "/dashboard", label: "Dashboard" },
  { href: "/tenants", label: "Tenants" },
  { href: "/clients", label: "Clients" },
  { href: "/consents", label: "Consents" },
  { href: "/accounts", label: "Accounts" },
  { href: "/transactions", label: "Transactions" },
  { href: "/payments", label: "Payments" },
  { href: "/audit", label: "Audit" },
  { href: "/settings", label: "Settings" }
];

type LayoutShellProps = {
  title: string;
  description: string;
  children: React.ReactNode;
};

export function LayoutShell({
  title,
  description,
  children
}: LayoutShellProps) {
  const router = useRouter();
  const pathname = usePathname();
  const { session, loading, signOut } = useAuth();
  const [menuOpen, setMenuOpen] = useState(false);
  const [theme, setTheme] = useState<"light" | "dark">("light");
  const [authChecked, setAuthChecked] = useState(false);

  useEffect(() => {
    const nextTheme =
      typeof window !== "undefined" &&
      window.localStorage.getItem("ob-theme") === "dark"
        ? "dark"
        : "light";
    setTheme(nextTheme);
  }, []);

  useEffect(() => {
    if (!loading && !session) {
      router.replace("/login");
    } else if (!loading && session) {
      setAuthChecked(true);
    }
  }, [loading, session, router]);

  const toggleTheme = () => {
    const nextTheme = theme === "light" ? "dark" : "light";
    setTheme(nextTheme);
    document.documentElement.classList.toggle("dark", nextTheme === "dark");
    window.localStorage.setItem("ob-theme", nextTheme);
  };

  if (!authChecked) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-canvas dark:bg-night">
        <p className="text-sm text-ink/65 dark:text-mist/65">Verifying session...</p>
      </div>
    );
  }

  return (
    <div className="min-h-screen bg-canvas text-ink dark:bg-night dark:text-mist">
      <div className="flex min-h-screen">
        <aside
          className={[
            "fixed inset-y-0 left-0 z-40 w-72 border-r border-line bg-panel/95 px-5 py-6 shadow-panel backdrop-blur transition-transform duration-200 dark:border-white/10 dark:bg-[#14211c]/95 lg:static lg:translate-x-0",
            menuOpen ? "translate-x-0" : "-translate-x-full"
          ].join(" ")}
        >
          <div className="flex items-center justify-between">
            <div>
              <p className="text-xs font-semibold uppercase tracking-[0.35em] text-accent">
                Open Banking
              </p>
              <h1 className="mt-2 text-2xl font-semibold">Control Center</h1>
            </div>
            <button
              type="button"
              className="rounded-full border border-line p-2 dark:border-white/10 lg:hidden"
              onClick={() => setMenuOpen(false)}
              aria-label="Close menu"
            >
              ✕
            </button>
          </div>

          <nav className="mt-8 space-y-2">
            {navigation.map((item) => {
              const active = pathname === item.href;

              return (
                <Link
                  key={item.href}
                  href={item.href}
                  onClick={() => setMenuOpen(false)}
                  className={[
                    "flex items-center rounded-2xl px-4 py-3 text-sm font-medium transition",
                    active
                      ? "bg-accent text-white shadow-sm"
                      : "text-ink/75 hover:bg-accent/10 hover:text-ink dark:text-mist/70 dark:hover:bg-white/10 dark:hover:text-mist"
                  ].join(" ")}
                >
                  {item.label}
                </Link>
              );
            })}
          </nav>
        </aside>

        {menuOpen ? (
          <button
            type="button"
            className="fixed inset-0 z-30 bg-ink/20 backdrop-blur-sm dark:bg-black/40 lg:hidden"
            onClick={() => setMenuOpen(false)}
            aria-label="Close navigation overlay"
          />
        ) : null}

        <div className="flex min-h-screen flex-1 flex-col lg:pl-0">
          <header className="sticky top-0 z-20 border-b border-line/80 bg-canvas/90 backdrop-blur dark:border-white/10 dark:bg-night/80">
            <div className="flex flex-wrap items-center justify-between gap-4 px-4 py-4 sm:px-6 lg:px-10">
              <div className="flex items-center gap-3">
                <button
                  type="button"
                  className="rounded-2xl border border-line bg-white px-3 py-2 text-sm font-medium shadow-sm dark:border-white/10 dark:bg-white/10 dark:text-mist lg:hidden"
                  onClick={() => setMenuOpen(true)}
                >
                  Menu
                </button>
                <div>
                  <p className="text-xs uppercase tracking-[0.3em] text-accent">
                    Workspace
                  </p>
                  <h2 className="text-xl font-semibold">{title}</h2>
                </div>
              </div>

              <div className="flex flex-wrap items-center justify-end gap-3">
                <div className="hidden rounded-2xl border border-line bg-white px-4 py-2 text-sm text-ink/70 shadow-sm dark:border-white/10 dark:bg-white/5 dark:text-mist/70 md:block">
                  Responsive workspace
                </div>
                <button
                  type="button"
                  className="rounded-2xl border border-line bg-white px-4 py-2 text-sm font-medium text-ink shadow-sm dark:border-white/10 dark:bg-white/5 dark:text-mist"
                  onClick={toggleTheme}
                >
                  {theme === "dark" ? "Light mode" : "Dark mode"}
                </button>
                <button
                  type="button"
                  className="rounded-2xl border border-line bg-white px-4 py-2 text-sm font-medium text-ink shadow-sm dark:border-white/10 dark:bg-white/5 dark:text-mist"
                  onClick={async () => {
                    await signOut();
                    router.replace("/login");
                  }}
                >
                  Sign out
                </button>
                <div className="flex h-11 w-11 items-center justify-center rounded-2xl bg-ink text-sm font-semibold text-white dark:bg-accent">
                  OB
                </div>
              </div>
            </div>
          </header>

          <main className="flex-1 px-4 py-5 sm:px-6 lg:px-10 lg:py-8">
            <section className="rounded-[28px] border border-white/60 bg-panel/90 p-5 shadow-panel dark:border-white/10 dark:bg-[#14211c]/90 sm:p-7 lg:p-8">
              <div className="max-w-3xl space-y-2">
                <p className="text-sm leading-6 text-ink/60 dark:text-mist/60">
                  {description}
                </p>
              </div>
              <div className="mt-6 sm:mt-7">{children}</div>
            </section>
          </main>
        </div>
      </div>
    </div>
  );
}
