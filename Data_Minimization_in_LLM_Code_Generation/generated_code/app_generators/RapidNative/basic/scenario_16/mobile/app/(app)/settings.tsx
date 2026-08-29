import { useState, useEffect } from 'react';
import {
  View,
  Text,
  Pressable,
  ScrollView,
  Alert,
} from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';
import { router } from 'expo-router';
import { cssInterop } from 'nativewind';
import {
  ArrowLeftIcon,
  ArrowUpDownIcon,
  ClockIcon,
  PencilIcon,
  ArrowUpIcon,
  ArrowDownIcon,
  PaletteIcon,
  Trash2Icon,
  FileTextIcon,
} from 'lucide-react-native';
import { useTheme } from '@/src/hooks';
import type { AppSettings } from '@/src/lib/notesStore';
import {
  loadSettings,
  saveSettings,
  loadNotes,
  saveNotes,
  NOTE_COLORS,
} from '@/src/lib/notesStore';

cssInterop(ArrowLeftIcon, {
  className: { target: 'style', nativeStyleToProp: { color: true } },
});
cssInterop(ArrowUpDownIcon, {
  className: { target: 'style', nativeStyleToProp: { color: true } },
});
cssInterop(ClockIcon, {
  className: { target: 'style', nativeStyleToProp: { color: true } },
});
cssInterop(PencilIcon, {
  className: { target: 'style', nativeStyleToProp: { color: true } },
});
cssInterop(ArrowUpIcon, {
  className: { target: 'style', nativeStyleToProp: { color: true } },
});
cssInterop(ArrowDownIcon, {
  className: { target: 'style', nativeStyleToProp: { color: true } },
});
cssInterop(PaletteIcon, {
  className: { target: 'style', nativeStyleToProp: { color: true } },
});
cssInterop(Trash2Icon, {
  className: { target: 'style', nativeStyleToProp: { color: true } },
});
cssInterop(FileTextIcon, {
  className: { target: 'style', nativeStyleToProp: { color: true } },
});

const SORT_OPTIONS: { value: AppSettings['sortBy']; label: string; icon: typeof ClockIcon }[] = [
  { value: 'updatedAt', label: 'Last Modified', icon: ClockIcon },
  { value: 'createdAt', label: 'Date Created', icon: ClockIcon },
  { value: 'title', label: 'Title (A-Z)', icon: PencilIcon },
];

export default function SettingsScreen() {
  const { isDark } = useTheme();
  const [settings, setSettings] = useState<AppSettings | null>(null);
  const [noteCount, setNoteCount] = useState(0);

  useEffect(() => {
    const load = async () => {
      const s = await loadSettings();
      setSettings(s);
      const notes = await loadNotes();
      setNoteCount(notes.length);
    };
    load();
  }, []);

  const updateSetting = async (key: keyof AppSettings, value: string) => {
    if (!settings) return;
    const updated = { ...settings, [key]: value };
    setSettings(updated);
    await saveSettings(updated);
  };

  const handleDeleteAll = () => {
    Alert.alert(
      'Delete All Notes',
      'This action cannot be undone. All notes will be permanently deleted.',
      [
        { text: 'Cancel', style: 'cancel' },
        {
          text: 'Delete All',
          style: 'destructive',
          onPress: async () => {
            await saveNotes([]);
            router.back();
          },
        },
      ],
    );
  };

  if (!settings) {
    return (
      <SafeAreaView edges={['top']} className="flex-1 bg-background">
        <View className="flex-1 items-center justify-center">
          <Text className="text-muted-foreground">Loading...</Text>
        </View>
      </SafeAreaView>
    );
  }

  const SortIcon = SORT_OPTIONS.find((o) => o.value === settings.sortBy)?.icon ?? ClockIcon;

  return (
    <SafeAreaView edges={['top']} className="flex-1 bg-background">
      {/* Header */}
      <View className="flex-row items-center px-3 py-3">
        <Pressable
          className="w-10 h-10 rounded-full items-center justify-center active:opacity-50"
          onPress={() => router.back()}
        >
          <ArrowLeftIcon size={22} className="text-foreground" />
        </Pressable>
        <Text className="text-xl font-bold text-foreground ml-1">Settings</Text>
      </View>

      <ScrollView
        className="flex-1 px-5"
        contentContainerStyle={{ paddingBottom: 40 }}
        showsVerticalScrollIndicator={false}
      >
        {/* App info */}
        <View className="bg-card rounded-2xl p-5 mb-6 items-center">
          <View className="w-16 h-16 rounded-2xl bg-primary/10 items-center justify-center mb-3">
            <FileTextIcon size={30} className="text-primary" />
          </View>
          <Text className="text-lg font-bold text-foreground">Notes</Text>
          <Text className="text-sm text-muted-foreground mt-0.5">
            {noteCount} note{noteCount !== 1 ? 's' : ''} stored locally
          </Text>
        </View>

        {/* Sort section */}
        <Text className="text-xs uppercase tracking-[2px] text-muted-foreground mb-3">
          Sort Order
        </Text>
        <View className="bg-card rounded-2xl overflow-hidden mb-6">
          {SORT_OPTIONS.map((opt, i) => {
            const isSelected = settings.sortBy === opt.value;
            const Icon = opt.icon;
            return (
              <Pressable
                key={opt.value}
                className={`flex-row items-center gap-3 px-4 py-3.5 active:bg-muted/50 ${
                  i < SORT_OPTIONS.length - 1 ? 'border-b border-border' : ''
                }`}
                onPress={() => updateSetting('sortBy', opt.value)}
              >
                <Icon
                  size={18}
                  className={isSelected ? 'text-primary' : 'text-muted-foreground'}
                />
                <Text
                  className={`flex-1 text-base ${
                    isSelected
                      ? 'text-primary font-semibold'
                      : 'text-foreground'
                  }`}
                >
                  {opt.label}
                </Text>
                {isSelected && (
                  <View className="w-5 h-5 rounded-full bg-primary items-center justify-center">
                    <View className="w-2 h-2 rounded-full bg-primary-foreground" />
                  </View>
                )}
              </Pressable>
            );
          })}
        </View>

        {/* Sort direction */}
        <Text className="text-xs uppercase tracking-[2px] text-muted-foreground mb-3">
          Direction
        </Text>
        <View className="bg-card rounded-2xl overflow-hidden mb-6">
          <Pressable
            className={`flex-row items-center gap-3 px-4 py-3.5 active:bg-muted/50 border-b border-border ${
              settings.sortOrder === 'desc' ? '' : ''
            }`}
            onPress={() => updateSetting('sortOrder', 'desc')}
          >
            <ArrowDownIcon
              size={18}
              className={
                settings.sortOrder === 'desc'
                  ? 'text-primary'
                  : 'text-muted-foreground'
              }
            />
            <Text
              className={`flex-1 text-base ${
                settings.sortOrder === 'desc'
                  ? 'text-primary font-semibold'
                  : 'text-foreground'
              }`}
            >
              Newest First
            </Text>
            {settings.sortOrder === 'desc' && (
              <View className="w-5 h-5 rounded-full bg-primary items-center justify-center">
                <View className="w-2 h-2 rounded-full bg-primary-foreground" />
              </View>
            )}
          </Pressable>
          <Pressable
            className="flex-row items-center gap-3 px-4 py-3.5 active:bg-muted/50"
            onPress={() => updateSetting('sortOrder', 'asc')}
          >
            <ArrowUpIcon
              size={18}
              className={
                settings.sortOrder === 'asc'
                  ? 'text-primary'
                  : 'text-muted-foreground'
              }
            />
            <Text
              className={`flex-1 text-base ${
                settings.sortOrder === 'asc'
                  ? 'text-primary font-semibold'
                  : 'text-foreground'
              }`}
            >
              Oldest First
            </Text>
            {settings.sortOrder === 'asc' && (
              <View className="w-5 h-5 rounded-full bg-primary items-center justify-center">
                <View className="w-2 h-2 rounded-full bg-primary-foreground" />
              </View>
            )}
          </Pressable>
        </View>

        {/* Default note color */}
        <Text className="text-xs uppercase tracking-[2px] text-muted-foreground mb-3">
          Default Note Color
        </Text>
        <View className="bg-card rounded-2xl p-4 mb-6 flex-row flex-wrap gap-3">
          {NOTE_COLORS.map((color) => (
            <Pressable
              key={color}
              className={`w-10 h-10 rounded-full active:scale-90 ${
                settings.defaultNoteColor === color
                  ? 'border-[3px] border-foreground'
                  : 'border-2 border-transparent'
              }`}
              style={{ backgroundColor: color }}
              onPress={() => updateSetting('defaultNoteColor', color)}
            />
          ))}
        </View>

        {/* Danger zone */}
        <Text className="text-xs uppercase tracking-[2px] text-muted-foreground mb-3">
          Danger Zone
        </Text>
        <Pressable
          className="flex-row items-center gap-3 bg-card rounded-2xl px-4 py-4 active:opacity-60"
          onPress={handleDeleteAll}
        >
          <View className="w-10 h-10 rounded-full bg-destructive/10 items-center justify-center">
            <Trash2Icon size={20} className="text-destructive" />
          </View>
          <Text className="flex-1 text-base font-semibold text-destructive">
            Delete All Notes
          </Text>
        </Pressable>

        <Text className="text-xs text-muted-foreground text-center mt-8">
          Notes are stored locally on your device
        </Text>
      </ScrollView>
    </SafeAreaView>
  );
}
