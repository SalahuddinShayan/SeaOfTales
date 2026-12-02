import type { Metadata } from "next";
import { Geist, Geist_Mono } from "next/font/google";
import { AuthProvider } from "@/components/auth/AuthProvider";
import { SiteThemeProvider } from "@/components/site/SiteThemeProvider";
import { canonicalSiteUrl } from "@/lib/site-config.mjs";
import "./globals.css";

const geistSans = Geist({
  variable: "--font-geist-sans",
  subsets: ["latin"],
});

const geistMono = Geist_Mono({
  variable: "--font-geist-mono",
  subsets: ["latin"],
});

export const metadata: Metadata = {
  metadataBase: new URL(canonicalSiteUrl()),
  title: {
    default: "Sea of Tales",
    template: "%s | Sea of Tales",
  },
  description:
    "Stories from around the world, flowing together in the Sea of Tales.",
};

export default function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  return (
    <html lang="en">
      <body className={`${geistSans.variable} ${geistMono.variable}`}>
        <SiteThemeProvider>
          <AuthProvider>{children}</AuthProvider>
        </SiteThemeProvider>
      </body>
    </html>
  );
}
