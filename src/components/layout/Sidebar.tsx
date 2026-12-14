import React from 'react';
import {
  Home,
  CheckCircle2,
  Calendar,
  GraduationCap,
  MoreHorizontal,
  CheckSquare,
  Sun,
  Moon,
} from 'lucide-react';
import { NavTab } from './BottomNav';
import { CURRENT_APP_VERSION, CURRENT_SITE_VERSION } from '../../utils/updater';
import { useUiStyle } from '../../utils/preferences';

export interface SidebarProps {
  activeTab: NavTab;
  onTabChange: (tab: NavTab) => void;
  isDark: boolean;
  onToggleTheme: () => void;
  termName?: string;
  onOpenSemesterSwitcher?: () => void;
  pendingTasksCount?: number;
}

export const Sidebar: React.FC<SidebarProps> = ({
  activeTab,
  onTabChange,
  isDark,
  onToggleTheme,
  termName,
  onOpenSemesterSwitcher,
  pendingTasksCount,
}) => {
  const isExpressive = useUiStyle() === 'expressive';
  const navItems = [
    { id: 'home' as NavTab, label: 'Home', icon: Home, description: 'Dashboard & Today' },
    { id: 'attendance' as NavTab, label: 'Attendance', icon: CheckCircle2, description: 'Subjects & Safe Bunks' },
    { id: 'timetable' as NavTab, label: 'Timetable', icon: Calendar, description: 'Weekly Schedule' },
    {
      id: 'tasks' as NavTab,
      label: 'Tasks & Exams',
      icon: CheckSquare,
      description: 'Assignments & Deadlines',
      badge: pendingTasksCount,
    },
    { id: 'grades' as NavTab, label: 'Grades', icon: GraduationCap, description: 'GPA & Performance' },
    { id: 'more' as NavTab, label: 'More', icon: MoreHorizontal, description: 'Settings & Storage' },
  ];

  if (isExpressive) {
    return (
      <aside
        className="hidden lg:flex flex-col w-72 bg-[var(--md-surface-container-low)] h-screen sticky top-0 flex-shrink-0 z-30 select-none justify-between p-4"
        aria-label="Desktop Navigation Sidebar"
      >
        <div>
          <div className="px-3 py-4 mb-2">
            <div className="flex items-center gap-3">
              <div className="w-11 h-11 rounded-[18px] bg-[var(--md-primary)] text-[var(--md-on-primary)] flex items-center justify-center font-black text-xl shadow-md flex-shrink-0">
                S
              </div>
              <div className="min-w-0 flex-1">
                <h1 className="text-xl font-extrabold text-[var(--md-on-surface)] tracking-tight flex items-center gap-1.5 flex-wrap">
                  Spirit
                  <span className="text-[10px] font-bold px-2 py-0.5 rounded-full bg-[var(--md-primary-container)] text-[var(--md-on-primary-container)] font-mono">
                    v{CURRENT_APP_VERSION}
                  </span>
                </h1>
                {onOpenSemesterSwitcher ? (
                  <button
                    type="button"
                    onClick={onOpenSemesterSwitcher}
                    className="mt-1 inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full bg-[var(--md-surface-container-high)] text-[var(--md-on-surface-variant)] hover:bg-[var(--md-secondary-container)] hover:text-[var(--md-on-secondary-container)] text-xs font-semibold transition-colors text-left cursor-pointer max-w-full"
                    title="Click to switch or manage semesters"
                  >
                    <span className="truncate">{termName || 'Semester 1'}</span>
                    <span className="text-[10px]">&rarr;</span>
                  </button>
                ) : (
                  <p className="text-xs text-[var(--md-on-surface-variant)] truncate mt-0.5">
                    {termName || 'Semester Dashboard'}
                  </p>
                )}
              </div>
            </div>
          </div>

          <nav className="space-y-1.5 mt-2" aria-label="Main Navigation">
            {navItems.map(item => {
              const Icon = item.icon;
              const isActive = activeTab === item.id;

              return (
                <button
                  key={item.id}
                  onClick={() => onTabChange(item.id)}
                  className={`w-full flex items-center gap-3.5 px-4 py-3 rounded-full text-sm transition-all m3-spring cursor-pointer ${
                    isActive
                      ? 'bg-[var(--md-secondary-container)] text-[var(--md-on-secondary-container)] font-bold shadow-xs'
                      : 'text-[var(--md-on-surface-variant)] hover:bg-[var(--md-surface-container-high)] hover:text-[var(--md-on-surface)] font-medium'
                  }`}
                  aria-current={isActive ? 'page' : undefined}
                >
                  <Icon
                    className={`w-5 h-5 flex-shrink-0 ${
                      isActive ? 'stroke-[2.4]' : 'stroke-[1.9]'
                    }`}
                  />
                  <div className="text-left min-w-0 flex-1 flex items-center justify-between gap-2">
                    <span className="truncate">{item.label}</span>
                    {item.badge !== undefined && item.badge > 0 && (
                      <span className="px-2 py-0.5 rounded-full text-[10px] font-black bg-[var(--md-primary)] text-[var(--md-on-primary)]">
                        {item.badge}
                      </span>
                    )}
                  </div>
                </button>
              );
            })}
          </nav>
        </div>

        <div className="pt-3">
          <button
            onClick={onToggleTheme}
            className="w-full flex items-center justify-between px-4 py-3 rounded-full text-xs font-bold bg-[var(--md-surface-container)] text-[var(--md-on-surface)] hover:bg-[var(--md-surface-container-high)] transition-colors m3-spring min-h-[46px] cursor-pointer"
            aria-label={isDark ? 'Switch to light theme' : 'Switch to dark theme'}
          >
            <span className="flex items-center gap-2.5">
              {isDark ? <Moon className="w-4 h-4 text-[var(--md-primary)]" /> : <Sun className="w-4 h-4 text-amber-500" />}
              <span>{isDark ? 'Dark Mode' : 'Light Mode'}</span>
            </span>
            <span className="text-[11px] text-[var(--md-on-surface-variant)] font-mono">
              {isDark ? 'ON' : 'OFF'}
            </span>
          </button>
        </div>
      </aside>
    );
  }

  return (
    <aside
      className="hidden lg:flex flex-col w-64 xl:w-72 bg-white dark:bg-gray-900 border-r border-gray-200/80 dark:border-gray-800 h-screen sticky top-0 flex-shrink-0 z-30 select-none justify-between"
      aria-label="Desktop Navigation Sidebar"
    >
      {/* Top Brand Section */}
      <div>
        <div className="p-6 border-b border-gray-100 dark:border-gray-800/80">
          <div className="flex items-center gap-3">
            <div className="w-10 h-10 rounded-2xl bg-indigo-600 flex items-center justify-center text-white font-black text-xl shadow-md shadow-indigo-200 dark:shadow-none flex-shrink-0">
              S
            </div>
            <div className="min-w-0 flex-1">
              <h1 className="text-lg font-black text-gray-900 dark:text-white tracking-tight flex items-center gap-1.5 flex-wrap">
                Spirit
                <span className="text-[10px] font-bold px-1.5 py-0.5 rounded-full bg-indigo-50 dark:bg-indigo-950/80 text-indigo-600 dark:text-indigo-400 font-mono" title="Native Android APK Version">
                  v{CURRENT_APP_VERSION}
                </span>
                <span className="text-[9px] font-semibold px-1.5 py-0.5 rounded-full bg-emerald-50 dark:bg-emerald-950/80 text-emerald-600 dark:text-emerald-400 font-mono" title="Live Site / Web Bundle Version">
                  site v{CURRENT_SITE_VERSION}
                </span>
              </h1>
              {onOpenSemesterSwitcher ? (
                <button
                  type="button"
                  onClick={onOpenSemesterSwitcher}
                  className="text-xs text-gray-500 hover:text-indigo-600 dark:text-gray-400 dark:hover:text-indigo-400 truncate flex items-center gap-1 transition-colors mt-0.5 text-left group cursor-pointer"
                  title="Click to switch or manage semesters"
                >
                  <span className="group-hover:underline truncate">{termName || 'Semester 1'}</span>
                  <span className="text-[10px] text-indigo-500 font-bold opacity-75 group-hover:opacity-100">&rarr;</span>
                </button>
              ) : (
                <p className="text-xs text-gray-500 dark:text-gray-400 truncate">
                  {termName || 'Semester Dashboard'}
                </p>
              )}
            </div>
          </div>
        </div>

        {/* Navigation Items */}
        <nav className="p-3 space-y-1.5" aria-label="Main Navigation">
          {navItems.map(item => {
            const Icon = item.icon;
            const isActive = activeTab === item.id;

            return (
              <button
                key={item.id}
                onClick={() => onTabChange(item.id)}
                className={`w-full flex items-center gap-3 px-3.5 py-2.5 rounded-2xl font-medium text-sm transition-all focus-visible:ring-2 focus-visible:ring-indigo-500 focus-visible:outline-none cursor-pointer ${
                  isActive
                    ? 'bg-indigo-50 dark:bg-indigo-950/60 text-indigo-600 dark:text-indigo-400 font-bold shadow-xs border border-indigo-100/80 dark:border-indigo-900/40'
                    : 'text-gray-600 dark:text-gray-400 hover:bg-gray-100 dark:hover:bg-gray-800 hover:text-gray-900 dark:hover:text-white'
                }`}
                aria-current={isActive ? 'page' : undefined}
              >
                <Icon
                  className={`w-5 h-5 flex-shrink-0 transition-transform ${
                    isActive ? 'scale-110 stroke-[2.5]' : 'stroke-2'
                  }`}
                />
                <div className="text-left min-w-0 flex-1">
                  <div className="flex items-center justify-between">
                    <span className="block leading-none">{item.label}</span>
                    {item.badge !== undefined && item.badge > 0 && (
                      <span className="px-2 py-0.2 rounded-full text-[10px] font-bold bg-indigo-100 text-indigo-700 dark:bg-indigo-900 dark:text-indigo-200">
                        {item.badge}
                      </span>
                    )}
                  </div>
                  <span className="text-[11px] text-gray-400 dark:text-gray-500 font-normal leading-tight mt-0.5 block truncate">
                    {item.description}
                  </span>
                </div>
              </button>
            );
          })}
        </nav>
      </div>

      {/* Footer / Theme Toggle */}
      <div className="p-4 border-t border-gray-100 dark:border-gray-800/80">
        <button
          onClick={onToggleTheme}
          className="w-full flex items-center justify-between px-3.5 py-2.5 rounded-xl text-xs font-semibold text-gray-700 dark:text-gray-300 hover:bg-gray-100 dark:hover:bg-gray-800 transition-colors focus-visible:ring-2 focus-visible:ring-indigo-500 focus-visible:outline-none min-h-[44px]"
          aria-label={isDark ? 'Switch to light theme' : 'Switch to dark theme'}
        >
          <span className="flex items-center gap-2">
            {isDark ? <Moon className="w-4 h-4 text-indigo-400" /> : <Sun className="w-4 h-4 text-amber-500" />}
            <span>{isDark ? 'Dark Mode' : 'Light Mode'}</span>
          </span>
          <span className="text-[11px] text-gray-400 font-mono">
            {isDark ? 'ON' : 'OFF'}
          </span>
        </button>
      </div>
    </aside>
  );
};
