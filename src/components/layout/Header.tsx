import React from 'react';
import { Moon, Sun, CheckSquare, ChevronDown } from 'lucide-react';
import { useUiStyle } from '../../utils/preferences';

interface HeaderProps {
  title: string;
  subtitle?: string;
  isDark: boolean;
  onToggleTheme: () => void;
  rightAction?: React.ReactNode;
  onOpenSemesterSwitcher?: () => void;
  onOpenTasks?: () => void;
  pendingTasksCount?: number;
}

export const Header: React.FC<HeaderProps> = ({
  title,
  subtitle,
  isDark,
  onToggleTheme,
  rightAction,
  onOpenSemesterSwitcher,
  onOpenTasks,
  pendingTasksCount,
}) => {
  const isExpressive = useUiStyle() === 'expressive';

  if (isExpressive) {
    return (
      <header className="sticky top-0 z-30 bg-[var(--md-surface)]/90 backdrop-blur-xl px-4 sm:px-6 pt-3 pb-2.5 flex items-center justify-between gap-3">
        <div className="min-w-0 flex-1">
          <div className="flex items-center gap-2.5">
            <span className="w-3 h-3 rounded-full bg-[var(--md-primary)] inline-block flex-shrink-0" />
            <h1 className="text-xl font-extrabold tracking-tight text-[var(--md-on-surface)] truncate">
              {title}
            </h1>
          </div>
          {subtitle && (
            onOpenSemesterSwitcher ? (
              <button
                type="button"
                onClick={onOpenSemesterSwitcher}
                className="mt-1 inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full bg-[var(--md-secondary-container)] text-[var(--md-on-secondary-container)] text-[11px] font-bold tracking-tight transition-transform active:scale-95 cursor-pointer"
                title="Change active semester"
              >
                <span className="truncate max-w-[180px]">{subtitle}</span>
                <ChevronDown className="w-3 h-3 flex-shrink-0" />
              </button>
            ) : (
              <p className="text-xs text-[var(--md-on-surface-variant)] font-medium mt-0.5 truncate pl-5">
                {subtitle}
              </p>
            )
          )}
        </div>

        <div className="flex items-center gap-2 flex-shrink-0">
          {rightAction}

          {onOpenTasks && (
            <button
              type="button"
              onClick={onOpenTasks}
              className="relative p-2.5 rounded-full bg-[var(--md-surface-container-high)] text-[var(--md-on-surface)] hover:bg-[var(--md-primary-container)] hover:text-[var(--md-on-primary-container)] transition-all m3-spring min-h-[42px] min-w-[42px] flex items-center justify-center cursor-pointer"
              aria-label="Tasks and Exams"
              title="Tasks & Exams"
            >
              <CheckSquare className="w-4 h-4" />
              {pendingTasksCount !== undefined && pendingTasksCount > 0 && (
                <span className="absolute -top-0.5 -right-0.5 px-1.5 py-0.2 rounded-full text-[9px] font-black bg-[var(--md-primary)] text-[var(--md-on-primary)] min-w-[17px] text-center shadow-xs">
                  {pendingTasksCount}
                </span>
              )}
            </button>
          )}

          <button
            onClick={onToggleTheme}
            className="p-2.5 rounded-full bg-[var(--md-surface-container-high)] text-[var(--md-on-surface)] hover:bg-[var(--md-primary-container)] hover:text-[var(--md-on-primary-container)] transition-all m3-spring min-h-[42px] min-w-[42px] flex items-center justify-center cursor-pointer"
            aria-label={isDark ? 'Switch to light mode' : 'Switch to dark mode'}
          >
            {isDark ? <Sun className="w-4 h-4 text-amber-400" /> : <Moon className="w-4 h-4 text-[var(--md-primary)]" />}
          </button>
        </div>
      </header>
    );
  }

  return (
    <header className="sticky top-0 z-30 bg-white/90 dark:bg-gray-900/90 backdrop-blur-md border-b border-gray-100 dark:border-gray-800 px-4 py-3 flex items-center justify-between">
      <div>
        <h1 className="text-lg font-bold text-gray-900 dark:text-white tracking-tight flex items-center gap-2">
          <span className="w-2.5 h-2.5 rounded-full bg-indigo-600 inline-block" />
          {title}
        </h1>
        {subtitle && (
          onOpenSemesterSwitcher ? (
            <button
              type="button"
              onClick={onOpenSemesterSwitcher}
              className="text-xs text-gray-500 dark:text-gray-400 font-medium hover:text-indigo-600 dark:hover:text-indigo-400 flex items-center gap-1 transition-colors text-left cursor-pointer"
              title="Change active semester"
            >
              <span>{subtitle}</span>
              <span className="text-[10px] text-indigo-500 font-bold">&#9662;</span>
            </button>
          ) : (
            <p className="text-xs text-gray-500 dark:text-gray-400 font-medium">{subtitle}</p>
          )
        )}
      </div>

      <div className="flex items-center gap-2">
        {rightAction}

        {onOpenTasks && (
          <button
            type="button"
            onClick={onOpenTasks}
            className="relative p-2 rounded-xl text-gray-500 hover:text-indigo-600 dark:text-gray-400 dark:hover:text-white bg-gray-100 dark:bg-gray-800 transition-colors min-h-[36px] min-w-[36px] flex items-center justify-center cursor-pointer"
            aria-label="Tasks and Exams"
            title="Tasks & Exams"
          >
            <CheckSquare className="w-4 h-4" />
            {pendingTasksCount !== undefined && pendingTasksCount > 0 && (
              <span className="absolute -top-1 -right-1 px-1.5 py-0.2 rounded-full text-[9px] font-black bg-indigo-600 text-white min-w-[16px] text-center shadow-xs">
                {pendingTasksCount}
              </span>
            )}
          </button>
        )}

        <button
          onClick={onToggleTheme}
          className="p-2 rounded-xl text-gray-500 hover:text-gray-900 dark:text-gray-400 dark:hover:text-white bg-gray-100 dark:bg-gray-800 transition-colors min-h-[36px] min-w-[36px] flex items-center justify-center cursor-pointer"
          aria-label={isDark ? 'Switch to light mode' : 'Switch to dark mode'}
        >
          {isDark ? <Sun className="w-4 h-4 text-amber-400" /> : <Moon className="w-4 h-4 text-indigo-600" />}
        </button>
      </div>
    </header>
  );
};
