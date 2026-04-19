import { createServerClient } from "@supabase/ssr";
import { NextResponse, type NextRequest } from "next/server";
import { isSupabaseConfigured, supabasePublicKey, supabaseUrl } from "./supabaseClient";

const PUBLIC_PATHS = ["/login"];

type CookieToSet = {
  name: string;
  value: string;
  options?: Parameters<NextResponse["cookies"]["set"]>[2];
};

function isPublicPath(pathname: string) {
  return PUBLIC_PATHS.some(
    (path) => pathname === path || pathname.startsWith(`${path}/`)
  );
}

function applyResponseState(
  response: NextResponse,
  cookiesToSet: CookieToSet[],
  headersToSet: Record<string, string>
) {
  cookiesToSet.forEach(({ name, value, options }) => {
    response.cookies.set(name, value, options);
  });

  Object.entries(headersToSet).forEach(([key, value]) => {
    response.headers.set(key, value);
  });

  return response;
}

export async function updateSession(request: NextRequest) {
  const { pathname, search } = request.nextUrl;
  const publicPath = isPublicPath(pathname);

  if (!isSupabaseConfigured) {
    if (!publicPath) {
      const loginUrl = new URL("/login", request.url);
      loginUrl.searchParams.set("redirect", `${pathname}${search}`);
      return NextResponse.redirect(loginUrl);
    }

    return NextResponse.next();
  }

  let pendingCookies: CookieToSet[] = [];
  let pendingHeaders: Record<string, string> = {};
  let response = NextResponse.next({ request });

  const supabase = createServerClient(supabaseUrl!, supabasePublicKey!, {
    cookies: {
      getAll() {
        return request.cookies.getAll().map(({ name, value }) => ({ name, value }));
      },
      setAll(cookiesToSet, headers) {
        pendingCookies = cookiesToSet;
        pendingHeaders = headers;

        cookiesToSet.forEach(({ name, value }) => {
          request.cookies.set(name, value);
        });

        response = applyResponseState(NextResponse.next({ request }), pendingCookies, pendingHeaders);
      }
    }
  });

  const { data } = await supabase.auth.getClaims();
  const claims = data?.claims ?? null;

  if (!claims && !publicPath) {
    const loginUrl = new URL("/login", request.url);
    loginUrl.searchParams.set("redirect", `${pathname}${search}`);
    return applyResponseState(
      NextResponse.redirect(loginUrl),
      pendingCookies,
      pendingHeaders
    );
  }

  if (claims && pathname === "/login") {
    return applyResponseState(
      NextResponse.redirect(new URL("/dashboard", request.url)),
      pendingCookies,
      pendingHeaders
    );
  }

  return applyResponseState(response, pendingCookies, pendingHeaders);
}
