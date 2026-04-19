import type { Config } from "tailwindcss";

const config: Config = {
  darkMode: "class",
  content: [
    "./app/**/*.{js,ts,jsx,tsx,mdx}",
    "./components/**/*.{js,ts,jsx,tsx,mdx}"
  ],
  theme: {
    extend: {
      colors: {
        canvas: "#f4f6f1",
        ink: "#112218",
        accent: "#0f766e",
        panel: "#fbfcf8",
        line: "#d8dfd2",
        night: "#0d1713",
        mist: "#d7e0d7"
      },
      boxShadow: {
        panel: "0 14px 40px rgba(17, 34, 24, 0.08)"
      }
    }
  },
  plugins: []
};

export default config;
