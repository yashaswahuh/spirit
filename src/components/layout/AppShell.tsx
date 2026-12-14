import React from 'react';
import { useLiveQuery } from 'dexie-react-hooks';
import { db } from '../../db/dexie';
import { Sidebar } from './Sidebar';
import { BottomNav, NavTab } from './BottomNav';
import { Header } from './Header';
import { useUiStyle } from '../../utils/preferences';

export interface AppShellProps {
  children: React.ReactNode;
  activeTab: NavTab;
  onTabChange: (tab: NavTab) => void;
  title: string;
  subtitle?: string;
  isDark: boolean;
  onToggleTheme: () => void;
  termName?: string;
  onOpenSemesterSwitcher?: () => void;
}

export const AppShell: React.FC<AppShellProps> = ({
  children,
  activeTab,
  onTabChange,
  title,
  subtitle,
  isDark,
  onToggleTheme,
  termName,
  onOpenSemesterSwitcher,
}) => {
  const pendingTasksCount = useLiveQuery(
    () => db.task.filter(t => t.deleted_at === null && !t.done).count()
  ) || 0;
  const uiStyle = useUiStyle();
  const isExpressive = uiStyle === 'expressive';

  return (
    <div
      className={`min-h-screen font-sans antialiased flex flex-col lg:flex-row ${
        isExpressive
          ? 'bg-[var(--md-surface)] text-[var(--md-on-surface)]'
          : 'bg-gray-50 dark:bg-black text-gray-900 dark:text-gray-100'
      }`}
    >
      {/* 1. Desktop Left Sidebar (Visible at >= 1024px) */}
      <Sidebar
        activeTab={activeTab}
        onTabChange={onTabChange}
        isDark={isDark}
        onToggleTheme={onToggleTheme}
        termName={termName}
        onOpenSemesterSwitcher={onOpenSemesterSwitcher}
        pendingTasksCount={pendingTasksCount}
      />

      {/* 2. Main Area (Mobile / Tablet / Desktop) */}
      <div className="flex-1 min-w-0 flex flex-col min-h-screen">
        {/* Mobile / Tablet Header (Hidden at >= 1024px) */}
        <div className="lg:hidden sticky top-0 z-30">
          <Header
            title={title}
            subtitle={subtitle}
            isDark={isDark}
            onToggleTheme={onToggleTheme}
            onOpenSemesterSwitcher={onOpenSemesterSwitcher}
            onOpenTasks={activeTab !== 'tasks' ? () => onTabChange('tasks') : undefined}
            pendingTasksCount={pendingTasksCount}
          />
        </div>

        {/* Content Area with bottom padding on mobile for BottomNav */}
        <main className={`flex-1 overflow-y-auto ${isExpressive ? 'pb-28 lg:pb-10' : 'pb-20 lg:pb-8'}`}>
          {children}
        </main>

        {/* Mobile / Tablet Bottom Navigation (Hidden at >= 1024px) */}
        <div className="lg:hidden">
          <BottomNav
            activeTab={activeTab}
            onTabChange={onTabChange}
            pendingTasksCount={pendingTasksCount}
          />
        </div>
      </div>
    </div>
  );
};
