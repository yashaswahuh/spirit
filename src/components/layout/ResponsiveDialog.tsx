import React, { useEffect } from 'react';
import { X } from 'lucide-react';
import { useUiStyle } from '../../utils/preferences';

export interface ResponsiveDialogProps {
  isOpen: boolean;
  onClose: () => void;
  title: string;
  description?: string;
  children: React.ReactNode;
  maxWidth?: 'sm' | 'md' | 'lg' | 'xl' | '2xl' | '3xl' | '4xl' | '5xl';
}

export const ResponsiveDialog: React.FC<ResponsiveDialogProps> = ({
  isOpen,
  onClose,
  title,
  description,
  children,
  maxWidth = 'md',
}) => {
  const isExpressive = useUiStyle() === 'expressive';
  // Close on Escape key
  useEffect(() => {
    const handleKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        onClose();
      }
    };
    if (isOpen) {
      window.addEventListener('keydown', handleKeyDown);
      document.body.style.overflow = 'hidden';
    }
    return () => {
      window.removeEventListener('keydown', handleKeyDown);
      document.body.style.overflow = '';
    };
  }, [isOpen, onClose]);

  if (!isOpen) return null;

  const maxWidthClasses = {
    sm: 'sm:max-w-sm',
    md: 'sm:max-w-md',
    lg: 'sm:max-w-lg',
    xl: 'sm:max-w-xl',
    '2xl': 'sm:max-w-2xl',
    '3xl': 'sm:max-w-3xl',
    '4xl': 'sm:max-w-4xl',
    '5xl': 'sm:max-w-5xl',
  }[maxWidth];

  return (
    <div
      className="fixed inset-0 z-50 flex items-end sm:items-center justify-center bg-black/65 backdrop-blur-md p-0 sm:p-4 overflow-y-auto animate-fade-in"
      role="dialog"
      aria-modal="true"
      aria-labelledby="responsive-dialog-title"
    >
      {/* Backdrop click dismiss */}
      <div
        className="fixed inset-0 -z-10"
        onClick={onClose}
        aria-hidden="true"
      />

      {/* Modal Dialog Content: Bottom sheet on phone (<640px), centered modal on tablet/desktop (>=640px) */}
      <div
        className={`w-full ${maxWidthClasses} max-h-[90vh] sm:max-h-[85vh] flex flex-col shadow-2xl relative z-10 my-0 sm:my-auto focus:outline-none transition-all ${
          isExpressive
            ? 'bg-[var(--md-surface-container-high)] text-[var(--md-on-surface)] rounded-t-[32px] sm:rounded-[32px]'
            : 'bg-white dark:bg-gray-900 rounded-t-[28px] sm:rounded-3xl border border-gray-100 dark:border-gray-800'
        }`}
      >
        {/* Sheet drag indicator on mobile */}
        <div className="w-12 h-1.5 bg-gray-300 dark:bg-gray-700 rounded-full mx-auto mt-3 mb-1 sm:hidden flex-shrink-0" />

        {/* Header */}
        <div
          className={`flex items-center justify-between px-6 py-4 flex-shrink-0 ${
            isExpressive ? '' : 'border-b border-gray-100 dark:border-gray-800/80'
          }`}
        >
          <div>
            <h2
              id="responsive-dialog-title"
              className={`text-base sm:text-lg font-bold tracking-tight ${
                isExpressive ? 'text-[var(--md-on-surface)] font-extrabold' : 'text-gray-900 dark:text-white'
              }`}
            >
              {title}
            </h2>
            {description && (
              <p
                className={`text-xs mt-0.5 ${
                  isExpressive ? 'text-[var(--md-on-surface-variant)]' : 'text-gray-500 dark:text-gray-400'
                }`}
              >
                {description}
              </p>
            )}
          </div>
          <button
            onClick={onClose}
            className={`p-1.5 min-h-[36px] min-w-[36px] flex items-center justify-center transition-all active:scale-95 cursor-pointer focus-visible:outline-none ${
              isExpressive
                ? 'rounded-full bg-[var(--md-surface-container-highest)] text-[var(--md-on-surface-variant)] hover:text-[var(--md-on-surface)]'
                : 'rounded-xl text-gray-400 hover:text-gray-600 dark:hover:text-gray-200 hover:bg-gray-100 dark:hover:bg-gray-800 focus-visible:ring-2 focus-visible:ring-indigo-500'
            }`}
            aria-label="Close dialog"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Body */}
        <div className="p-6 overflow-y-auto flex-1">
          {children}
        </div>
      </div>
    </div>
  );
};
