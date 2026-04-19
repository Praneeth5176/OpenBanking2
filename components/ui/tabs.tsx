"use client";

import { useState } from "react";

export type TabItem = {
  id: string;
  label: string;
  content: React.ReactNode;
};

type TabsProps = {
  items: TabItem[];
  defaultTabId?: string;
};

export function Tabs({ items, defaultTabId }: TabsProps) {
  const initialTab = defaultTabId ?? items[0]?.id ?? "";
  const [activeTab, setActiveTab] = useState(initialTab);
  const currentTab = items.find((item) => item.id === activeTab) ?? items[0];

  if (!currentTab) {
    return null;
  }

  return (
    <div className="rounded-[24px] border border-line bg-white p-5 dark:border-white/10 dark:bg-[#13201b] sm:p-6">
      <div className="flex flex-wrap gap-2 border-b border-line pb-4 dark:border-white/10">
        {items.map((item) => {
          const isActive = item.id === currentTab.id;

          return (
            <button
              key={item.id}
              type="button"
              onClick={() => setActiveTab(item.id)}
              className={[
                "rounded-full px-4 py-2 text-sm font-medium transition",
                isActive
                  ? "bg-accent text-white"
                  : "bg-canvas text-ink/70 hover:text-ink dark:bg-white/5 dark:text-mist/70 dark:hover:text-mist"
              ].join(" ")}
            >
              {item.label}
            </button>
          );
        })}
      </div>
      <div className="pt-6">{currentTab.content}</div>
    </div>
  );
}
