"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";

const navigationItems = [
  { href: "/admin/novels", label: "Novels", section: "novels" },
  { href: "/admin/people", label: "People", section: "people" },
  { href: "/admin/terminology", label: "Terminology", section: "terminology" },
  { href: "/admin/prompt-instructions", label: "Prompt instructions", section: "prompt-instructions" },
  { href: "/admin/invitations", label: "Author invitations", section: "invitations" },
  { href: "/admin/wallet", label: "Wallet", section: "wallet" },
  { href: "/admin/wallet-activity", label: "Wallet activity", section: "wallet-activity" },
  { href: "/admin/purchases", label: "Purchases", section: "purchases" },
  { href: "/admin/entitlements", label: "Entitlements", section: "entitlements" },
  { href: "/admin/gifts", label: "Gifts", section: "gifts" },
  { href: "/admin/comments", label: "Comments", section: "comments" },
  { href: "/admin/comment-reports", label: "Comment reports", section: "comment-reports" },
  { href: "/admin/contact", label: "Contact inbox", section: "contact" },
] as const;

export default function AdminNavigation() {
  const pathname = usePathname();

  return (
    <nav aria-label="Admin navigation" className="relative z-10 border-b border-white/15 bg-[#07141c] text-white">
      <div className="mx-auto flex max-w-7xl flex-wrap items-center gap-x-2 gap-y-2 px-4 py-3 sm:px-8 lg:px-12">
        <Link href="/admin/novels" className="mr-2 shrink-0 text-xs font-semibold tracking-[0.18em] text-white/90 hover:text-white sm:text-sm">
          ADMIN
        </Link>
        {navigationItems.map((item) => {
          const active = item.section === "novels"
            ? pathname.startsWith("/admin/novels") || pathname === "/novels/new"
            : pathname === item.href || pathname.startsWith(`${item.href}/`);

          return (
            <Link
              key={item.href}
              href={item.href}
              aria-current={active ? "page" : undefined}
              className={`rounded-full px-3 py-2 text-xs transition sm:text-sm ${
                active
                  ? "bg-white text-[#07141c]"
                  : "text-white/75 hover:bg-white/10 hover:text-white"
              }`}
            >
              {item.label}
            </Link>
          );
        })}
      </div>
    </nav>
  );
}
