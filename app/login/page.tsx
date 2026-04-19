"use client";

import { Suspense, useEffect, useState } from "react";
import { useRouter, useSearchParams } from "next/navigation";
import { getSupabaseClient, isSupabaseConfigured } from "@/lib/supabaseClient";
import { useAuth } from "@/components/auth-provider";
import Link from "next/link";
import { Eye, EyeOff } from "lucide-react";

const inputClassName =
  "w-full rounded-2xl border border-line bg-white px-4 py-3 text-sm text-ink outline-none dark:border-white/10 dark:bg-white/5 dark:text-mist";

function LoginContent() {
  const router = useRouter();
  const searchParams = useSearchParams();
  const redirectTo = searchParams.get("redirect") || "/dashboard";
  const { session, loading } = useAuth();
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [showPassword, setShowPassword] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [errorMessage, setErrorMessage] = useState("");

  useEffect(() => {
    if (!loading && session) {
      router.replace(redirectTo);
    }
  }, [loading, redirectTo, router, session]);

  const handleSubmit = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setErrorMessage("");

    const supabase = getSupabaseClient();
    if (!supabase || !isSupabaseConfigured) {
      setErrorMessage(
        "Supabase credentials are not configured. Add NEXT_PUBLIC_SUPABASE_URL and NEXT_PUBLIC_SUPABASE_PUBLISHABLE_KEY or the legacy NEXT_PUBLIC_SUPABASE_ANON_KEY to your environment."
      );
      return;
    }

    setSubmitting(true);
    const { error } = await supabase.auth.signInWithPassword({
      email,
      password
    });
    
    if (error) {
      console.error("Login error:", error);
      setErrorMessage(`Login failed: ${error.message}`);
      setSubmitting(false);
      return;
    }

    router.replace(redirectTo);
  };

  return (
    <main className="flex min-h-screen items-center justify-center bg-canvas px-4 py-8 dark:bg-night sm:py-10">
      <div className="grid w-full max-w-5xl gap-5 lg:grid-cols-[1.1fr,0.9fr] lg:gap-6">
        <section className="rounded-[32px] bg-ink px-6 py-8 text-white shadow-panel sm:px-8 sm:py-10">
          <p className="text-xs uppercase tracking-[0.35em] text-white/60">
            Open Banking
          </p>
          <h1 className="mt-4 text-4xl font-semibold leading-tight">
            Sign in to the control center
          </h1>
          <p className="mt-5 max-w-xl text-sm leading-7 text-white/70">
            Access tenants, accounts, transactions, payments, and audit logs
            through a protected operations workspace backed by Supabase auth.
          </p>
        </section>

        <section className="rounded-[32px] border border-white/60 bg-panel p-6 shadow-panel dark:border-white/10 dark:bg-[#14211c] sm:p-8">
          <p className="text-xs uppercase tracking-[0.35em] text-accent">
            Login
          </p>
          <h2 className="mt-3 text-3xl font-semibold text-ink dark:text-mist">
            Account access
          </h2>
          <p className="mt-3 text-sm text-ink/65 dark:text-mist/65">
            Use your Supabase email and password credentials.
          </p>

          <form onSubmit={handleSubmit} className="mt-8 space-y-5">
            <label className="block space-y-2">
              <span className="text-sm font-medium text-ink/70 dark:text-mist/70">Email</span>
              <input
                type="email"
                className={inputClassName}
                value={email}
                onChange={(event) => setEmail(event.target.value)}
                placeholder="operator@example.com"
                required
              />
            </label>

            <label className="block space-y-2">
              <span className="text-sm font-medium text-ink/70 dark:text-mist/70">Password</span>
              <div className="relative">
                <input
                  type={showPassword ? "text" : "password"}
                  className={inputClassName}
                  value={password}
                  onChange={(event) => setPassword(event.target.value)}
                  placeholder="Enter your password"
                  required
                />
                <button
                  type="button"
                  className="absolute right-3 top-1/2 -translate-y-1/2 text-ink/40 hover:text-ink/60 dark:text-mist/40 dark:hover:text-mist/60"
                  onClick={() => setShowPassword(!showPassword)}
                >
                  {showPassword ? <EyeOff size={18} /> : <Eye size={18} />}
                </button>
              </div>
            </label>

            {errorMessage ? (
              <div className="rounded-2xl bg-rose-100 px-4 py-3 text-sm text-rose-700">
                {errorMessage}
              </div>
            ) : null}

            <button
              type="submit"
              disabled={submitting}
              className="w-full rounded-2xl bg-accent px-4 py-3 text-sm font-semibold text-white disabled:cursor-not-allowed disabled:opacity-60"
            >
              {submitting ? "Signing in..." : "Sign in"}
            </button>

            <p className="text-center text-sm text-ink/65 dark:text-mist/65">
              Don't have an account?{" "}
              <Link href="/register" className="font-semibold text-accent hover:underline">
                Register
              </Link>
            </p>
          </form>
        </section>
      </div>
    </main>
  );
}

export default function LoginPage() {
  return (
    <Suspense
      fallback={
        <main className="flex min-h-screen items-center justify-center bg-canvas px-4 py-10 dark:bg-night">
          <div className="rounded-[32px] border border-white/60 bg-panel p-8 shadow-panel dark:border-white/10 dark:bg-[#14211c]">
            <p className="text-sm text-ink/65 dark:text-mist/65">Loading login...</p>
          </div>
        </main>
      }
    >
      <LoginContent />
    </Suspense>
  );
}
