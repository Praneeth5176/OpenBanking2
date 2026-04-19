"use client";

import { Suspense, useEffect, useState } from "react";
import { useRouter, useSearchParams } from "next/navigation";
import { getSupabaseClient, isSupabaseConfigured } from "@/lib/supabaseClient";
import { useAuth } from "@/components/auth-provider";
import Link from "next/link";
import { Eye, EyeOff, ShieldCheck } from "lucide-react";

const inputClassName =
  "w-full rounded-2xl border border-line bg-white px-4 py-3 text-sm text-ink outline-none dark:border-white/10 dark:bg-white/5 dark:text-mist";

function RegisterContent() {
  const router = useRouter();
  const searchParams = useSearchParams();
  const redirectTo = searchParams.get("redirect") || "/dashboard";
  const { session, loading } = useAuth();
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [confirmPassword, setConfirmPassword] = useState("");
  const [showPassword, setShowPassword] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [errorMessage, setErrorMessage] = useState("");
  const [successMessage, setSuccessMessage] = useState("");

  useEffect(() => {
    if (!loading && session) {
      router.replace(redirectTo);
    }
  }, [loading, redirectTo, router, session]);

  const handleSubmit = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setErrorMessage("");
    setSuccessMessage("");

    if (password !== confirmPassword) {
      setErrorMessage("Passwords do not match.");
      return;
    }

    if (password.length < 8 || !/[A-Z]/.test(password) || !/[0-9]/.test(password)) {
      setErrorMessage("Password does not meet the requirements.");
      return;
    }

    const supabase = getSupabaseClient();
    if (!supabase || !isSupabaseConfigured) {
      setErrorMessage(
        "Supabase credentials are not configured. Check your environment variables."
      );
      return;
    }

    setSubmitting(true);
    try {
      const { data, error } = await supabase.auth.signUp({
        email,
        password,
        options: {
          emailRedirectTo: `${window.location.origin}/login`,
        },
      });

      if (error) {
        console.error("Registration error:", error);
        setErrorMessage(`Registration failed: ${error.message}`);
        return;
      }

      if (data?.user?.identities?.length === 0) {
        setErrorMessage("This email is already registered. Please try signing in.");
      } else {
        setSuccessMessage("Registration successful! Please check your email for a confirmation link.");
      }
    } catch (err) {
      console.error("Unexpected registration error:", err);
      setErrorMessage("An unexpected error occurred during registration.");
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <main className="flex min-h-screen items-center justify-center bg-canvas px-4 py-8 dark:bg-night sm:py-10">
      <div className="grid w-full max-w-5xl gap-5 lg:grid-cols-[1.1fr,0.9fr] lg:gap-6">
        <section className="rounded-[32px] bg-ink px-6 py-8 text-white shadow-panel sm:px-8 sm:py-10">
          <p className="text-xs uppercase tracking-[0.35em] text-white/60">
            Open Banking
          </p>
          <h1 className="mt-4 text-4xl font-semibold leading-tight">
            Join the control center
          </h1>
          <p className="mt-5 max-w-xl text-sm leading-7 text-white/70">
            Create an account to manage tenants, accounts, transactions, and payments
            through our protected operations workspace.
          </p>
        </section>

        <section className="rounded-[32px] border border-white/60 bg-panel p-6 shadow-panel dark:border-white/10 dark:bg-[#14211c] sm:p-8">
          <p className="text-xs uppercase tracking-[0.35em] text-accent">
            Register
          </p>
          <h2 className="mt-3 text-3xl font-semibold text-ink dark:text-mist">
            Create account
          </h2>
          <p className="mt-3 text-sm text-ink/65 dark:text-mist/65">
            Sign up with your email and password.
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
                  placeholder="Create a password"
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
              <div className="mt-2 flex flex-wrap gap-x-4 gap-y-1">
                <p className={`text-[11px] flex items-center gap-1 ${password.length >= 8 ? 'text-emerald-600' : 'text-ink/40'}`}>
                  <ShieldCheck size={10} /> Min 8 chars
                </p>
                <p className={`text-[11px] flex items-center gap-1 ${/[A-Z]/.test(password) ? 'text-emerald-600' : 'text-ink/40'}`}>
                  <ShieldCheck size={10} /> Uppercase
                </p>
                <p className={`text-[11px] flex items-center gap-1 ${/[0-9]/.test(password) ? 'text-emerald-600' : 'text-ink/40'}`}>
                  <ShieldCheck size={10} /> Number
                </p>
              </div>
            </label>

            <label className="block space-y-2">
              <span className="text-sm font-medium text-ink/70 dark:text-mist/70">Confirm Password</span>
              <div className="relative">
                <input
                  type={showPassword ? "text" : "password"}
                  className={inputClassName}
                  value={confirmPassword}
                  onChange={(event) => setConfirmPassword(event.target.value)}
                  placeholder="Confirm your password"
                  required
                />
              </div>
            </label>

            {errorMessage ? (
              <div className="rounded-2xl bg-rose-100 px-4 py-3 text-sm text-rose-700">
                {errorMessage}
              </div>
            ) : null}

            {successMessage ? (
              <div className="rounded-2xl bg-emerald-100 px-4 py-3 text-sm text-emerald-700">
                {successMessage}
              </div>
            ) : null}

            <button
              type="submit"
              disabled={submitting}
              className="w-full rounded-2xl bg-accent px-4 py-3 text-sm font-semibold text-white disabled:cursor-not-allowed disabled:opacity-60"
            >
              {submitting ? "Creating account..." : "Register"}
            </button>

            <p className="text-center text-sm text-ink/65 dark:text-mist/65">
              Already have an account?{" "}
              <Link href="/login" className="font-semibold text-accent hover:underline">
                Sign in
              </Link>
            </p>
          </form>
        </section>
      </div>
    </main>
  );
}

export default function RegisterPage() {
  return (
    <Suspense
      fallback={
        <main className="flex min-h-screen items-center justify-center bg-canvas px-4 py-10 dark:bg-night">
          <div className="rounded-[32px] border border-white/60 bg-panel p-8 shadow-panel dark:border-white/10 dark:bg-[#14211c]">
            <p className="text-sm text-ink/65 dark:text-mist/65">Loading registration...</p>
          </div>
        </main>
      }
    >
      <RegisterContent />
    </Suspense>
  );
}
