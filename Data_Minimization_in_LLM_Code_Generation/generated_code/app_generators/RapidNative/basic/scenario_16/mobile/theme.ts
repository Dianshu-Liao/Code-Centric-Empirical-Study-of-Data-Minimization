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

// Warm amber/gold notepad palette
export const lightTheme = vars({
  "--radius": "14",

  "--background": "255 252 245",    // warm cream paper
  "--foreground": "45 35 10",       // dark brown ink

  "--card": "255 255 255",
  "--card-foreground": "45 35 10",

  "--popover": "255 255 255",
  "--popover-foreground": "45 35 10",

  "--primary": "184 134 11",        // dark goldenrod
  "--primary-foreground": "255 252 245",

  "--secondary": "255 248 225",     // pale gold
  "--secondary-foreground": "120 80 10",

  "--muted": "245 240 228",         // warm muted
  "--muted-foreground": "150 130 100",

  "--accent": "255 235 180",        // light amber
  "--accent-foreground": "100 70 10",

  "--destructive": "200 60 50",

  "--border": "235 225 205",
  "--input": "235 225 205",
  "--ring": "184 134 11",

  "--chart-1": "218 165 32",
  "--chart-2": "160 130 80",
  "--chart-3": "140 100 60",
  "--chart-4": "200 170 100",
  "--chart-5": "180 140 70",

  "--sidebar": "255 252 245",
  "--sidebar-foreground": "45 35 10",
  "--sidebar-primary": "184 134 11",
  "--sidebar-primary-foreground": "255 252 245",
  "--sidebar-accent": "255 248 225",
  "--sidebar-accent-foreground": "100 70 10",
  "--sidebar-border": "235 225 205",
  "--sidebar-ring": "184 134 11",
});

export const darkTheme = vars({
  "--radius": "14",

  "--background": "28 25 18",       // dark warm brown
  "--foreground": "240 230 210",    // warm cream text

  "--card": "35 30 20",
  "--card-foreground": "240 230 210",

  "--popover": "42 36 24",
  "--popover-foreground": "240 230 210",

  "--primary": "250 210 80",        // bright gold
  "--primary-foreground": "28 25 18",

  "--secondary": "45 38 22",
  "--secondary-foreground": "240 230 210",

  "--muted": "50 42 28",
  "--muted-foreground": "150 140 120",

  "--accent": "60 50 30",
  "--accent-foreground": "240 230 210",

  "--destructive": "239 90 80",

  "--border": "55 46 30",
  "--input": "55 46 30",
  "--ring": "250 210 80",

  "--chart-1": "250 210 80",
  "--chart-2": "200 170 100",
  "--chart-3": "180 150 90",
  "--chart-4": "220 190 110",
  "--chart-5": "160 130 80",

  "--sidebar": "28 25 18",
  "--sidebar-foreground": "240 230 210",
  "--sidebar-primary": "250 210 80",
  "--sidebar-primary-foreground": "28 25 18",
  "--sidebar-accent": "50 42 28",
  "--sidebar-accent-foreground": "240 230 210",
  "--sidebar-border": "55 46 30",
  "--sidebar-ring": "250 210 80",
});
