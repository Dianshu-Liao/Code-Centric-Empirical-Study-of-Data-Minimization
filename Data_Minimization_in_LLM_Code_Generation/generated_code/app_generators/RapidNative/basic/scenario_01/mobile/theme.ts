import { vars } from "nativewind";

export interface ThemeFonts {
  heading: {
    family: string;
    weights: Record<string, string>;
  };
  body: {
    family: string;
    weights: Record<string, string>;
  };
  mono: {
    family: string;
    weights: Record<string, string>;
  };
}

export const themeFonts: ThemeFonts = {
  heading: {
    family: 'Inter',
    weights: {
      normal: 'Inter_400Regular',
      medium: 'Inter_500Medium',
      semibold: 'Inter_600SemiBold',
      bold: 'Inter_700Bold',
    },
  },
  body: {
    family: 'Inter',
    weights: {
      normal: 'Inter_400Regular',
      medium: 'Inter_500Medium',
      semibold: 'Inter_600SemiBold',
    },
  },
  mono: {
    family: 'JetBrainsMono',
    weights: {
      normal: 'JetBrainsMono_400Regular',
      medium: 'JetBrainsMono_500Medium',
    },
  },
};

// Ocean / Weather palette — deep teal primary, soft sky canvas
export const lightTheme = vars({
  "--radius": "14",

  "--background": "240 248 250",
  "--foreground": "15 40 45",

  "--card": "255 255 255",
  "--card-foreground": "15 40 45",

  "--popover": "255 255 255",
  "--popover-foreground": "15 40 45",

  "--primary": "13 148 136",
  "--primary-foreground": "255 255 255",

  "--secondary": "209 250 246",
  "--secondary-foreground": "15 40 45",

  "--muted": "235 245 246",
  "--muted-foreground": "100 135 140",

  "--accent": "250 204 92",
  "--accent-foreground": "15 40 45",

  "--destructive": "220 68 68",

  "--border": "215 230 234",
  "--input": "215 230 234",
  "--ring": "94 234 212",

  "--chart-1": "13 148 136",
  "--chart-2": "250 204 92",
  "--chart-3": "56 189 248",
  "--chart-4": "168 85 247",
  "--chart-5": "251 146 60",

  "--sidebar": "245 250 251",
  "--sidebar-foreground": "15 40 45",
  "--sidebar-primary": "13 148 136",
  "--sidebar-primary-foreground": "255 255 255",
  "--sidebar-accent": "209 250 246",
  "--sidebar-accent-foreground": "15 40 45",
  "--sidebar-border": "215 230 234",
  "--sidebar-ring": "94 234 212",
});

export const darkTheme = vars({
  "--radius": "14",

  "--background": "10 28 35",
  "--foreground": "230 245 248",

  "--card": "18 40 48",
  "--card-foreground": "230 245 248",

  "--popover": "22 45 54",
  "--popover-foreground": "230 245 248",

  "--primary": "94 234 212",
  "--primary-foreground": "10 28 35",

  "--secondary": "25 54 64",
  "--secondary-foreground": "230 245 248",

  "--muted": "22 45 54",
  "--muted-foreground": "130 165 175",

  "--accent": "250 204 92",
  "--accent-foreground": "15 40 45",

  "--destructive": "248 113 113",

  "--border": "30 58 70",
  "--input": "30 58 70",
  "--ring": "94 234 212",

  "--chart-1": "94 234 212",
  "--chart-2": "250 204 92",
  "--chart-3": "56 189 248",
  "--chart-4": "168 85 247",
  "--chart-5": "251 146 60",

  "--sidebar": "18 40 48",
  "--sidebar-foreground": "230 245 248",
  "--sidebar-primary": "94 234 212",
  "--sidebar-primary-foreground": "10 28 35",
  "--sidebar-accent": "25 54 64",
  "--sidebar-accent-foreground": "230 245 248",
  "--sidebar-border": "30 58 70",
  "--sidebar-ring": "94 234 212",
});
