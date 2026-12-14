import {
  argbFromHex,
  hexFromArgb,
  Hct,
  SchemeExpressive,
  MaterialDynamicColors,
} from '@material/material-color-utilities';

export interface M3ColorTokens {
  primary: string;
  onPrimary: string;
  primaryContainer: string;
  onPrimaryContainer: string;
  secondary: string;
  onSecondary: string;
  secondaryContainer: string;
  onSecondaryContainer: string;
  tertiary: string;
  onTertiary: string;
  tertiaryContainer: string;
  onTertiaryContainer: string;
  surface: string;
  surfaceDim: string;
  surfaceContainerLowest: string;
  surfaceContainerLow: string;
  surfaceContainer: string;
  surfaceContainerHigh: string;
  surfaceContainerHighest: string;
  onSurface: string;
  onSurfaceVariant: string;
  outline: string;
  outlineVariant: string;
  error: string;
  onError: string;
  errorContainer: string;
  onErrorContainer: string;
}

const dynamicColors = new MaterialDynamicColors();

/**
 * Generates Material 3 Expressive tonal color tokens from a seed hex color.
 */
export function generateM3ExpressiveTokens(accentHex: string, isDark: boolean): M3ColorTokens {
  const sourceHct = Hct.fromInt(argbFromHex(accentHex));
  const scheme = new SchemeExpressive(sourceHct, isDark, 0.0);

  return {
    primary: hexFromArgb(dynamicColors.primary().getArgb(scheme)),
    onPrimary: hexFromArgb(dynamicColors.onPrimary().getArgb(scheme)),
    primaryContainer: hexFromArgb(dynamicColors.primaryContainer().getArgb(scheme)),
    onPrimaryContainer: hexFromArgb(dynamicColors.onPrimaryContainer().getArgb(scheme)),
    secondary: hexFromArgb(dynamicColors.secondary().getArgb(scheme)),
    onSecondary: hexFromArgb(dynamicColors.onSecondary().getArgb(scheme)),
    secondaryContainer: hexFromArgb(dynamicColors.secondaryContainer().getArgb(scheme)),
    onSecondaryContainer: hexFromArgb(dynamicColors.onSecondaryContainer().getArgb(scheme)),
    tertiary: hexFromArgb(dynamicColors.tertiary().getArgb(scheme)),
    onTertiary: hexFromArgb(dynamicColors.onTertiary().getArgb(scheme)),
    tertiaryContainer: hexFromArgb(dynamicColors.tertiaryContainer().getArgb(scheme)),
    onTertiaryContainer: hexFromArgb(dynamicColors.onTertiaryContainer().getArgb(scheme)),
    surface: hexFromArgb(dynamicColors.surface().getArgb(scheme)),
    surfaceDim: hexFromArgb(dynamicColors.surfaceDim().getArgb(scheme)),
    surfaceContainerLowest: hexFromArgb(dynamicColors.surfaceContainerLowest().getArgb(scheme)),
    surfaceContainerLow: hexFromArgb(dynamicColors.surfaceContainerLow().getArgb(scheme)),
    surfaceContainer: hexFromArgb(dynamicColors.surfaceContainer().getArgb(scheme)),
    surfaceContainerHigh: hexFromArgb(dynamicColors.surfaceContainerHigh().getArgb(scheme)),
    surfaceContainerHighest: hexFromArgb(dynamicColors.surfaceContainerHighest().getArgb(scheme)),
    onSurface: hexFromArgb(dynamicColors.onSurface().getArgb(scheme)),
    onSurfaceVariant: hexFromArgb(dynamicColors.onSurfaceVariant().getArgb(scheme)),
    outline: hexFromArgb(dynamicColors.outline().getArgb(scheme)),
    outlineVariant: hexFromArgb(dynamicColors.outlineVariant().getArgb(scheme)),
    error: hexFromArgb(dynamicColors.error().getArgb(scheme)),
    onError: hexFromArgb(dynamicColors.onError().getArgb(scheme)),
    errorContainer: hexFromArgb(dynamicColors.errorContainer().getArgb(scheme)),
    onErrorContainer: hexFromArgb(dynamicColors.onErrorContainer().getArgb(scheme)),
  };
}

/**
 * Applies Material 3 Expressive CSS variables to document.documentElement.
 */
export function applyM3ExpressiveTokens(accentHex: string, isDark: boolean): M3ColorTokens {
  const tokens = generateM3ExpressiveTokens(accentHex, isDark);

  if (typeof document !== 'undefined') {
    const rootStyle = document.documentElement.style;
    rootStyle.setProperty('--md-primary', tokens.primary);
    rootStyle.setProperty('--md-on-primary', tokens.onPrimary);
    rootStyle.setProperty('--md-primary-container', tokens.primaryContainer);
    rootStyle.setProperty('--md-on-primary-container', tokens.onPrimaryContainer);
    rootStyle.setProperty('--md-secondary', tokens.secondary);
    rootStyle.setProperty('--md-on-secondary', tokens.onSecondary);
    rootStyle.setProperty('--md-secondary-container', tokens.secondaryContainer);
    rootStyle.setProperty('--md-on-secondary-container', tokens.onSecondaryContainer);
    rootStyle.setProperty('--md-tertiary', tokens.tertiary);
    rootStyle.setProperty('--md-on-tertiary', tokens.onTertiary);
    rootStyle.setProperty('--md-tertiary-container', tokens.tertiaryContainer);
    rootStyle.setProperty('--md-on-tertiary-container', tokens.onTertiaryContainer);
    rootStyle.setProperty('--md-surface', tokens.surface);
    rootStyle.setProperty('--md-surface-dim', tokens.surfaceDim);
    rootStyle.setProperty('--md-surface-container-lowest', tokens.surfaceContainerLowest);
    rootStyle.setProperty('--md-surface-container-low', tokens.surfaceContainerLow);
    rootStyle.setProperty('--md-surface-container', tokens.surfaceContainer);
    rootStyle.setProperty('--md-surface-container-high', tokens.surfaceContainerHigh);
    rootStyle.setProperty('--md-surface-container-highest', tokens.surfaceContainerHighest);
    rootStyle.setProperty('--md-on-surface', tokens.onSurface);
    rootStyle.setProperty('--md-on-surface-variant', tokens.onSurfaceVariant);
    rootStyle.setProperty('--md-outline', tokens.outline);
    rootStyle.setProperty('--md-outline-variant', tokens.outlineVariant);
    rootStyle.setProperty('--md-error', tokens.error);
    rootStyle.setProperty('--md-on-error', tokens.onError);
    rootStyle.setProperty('--md-error-container', tokens.errorContainer);
    rootStyle.setProperty('--md-on-error-container', tokens.onErrorContainer);
  }

  return tokens;
}
