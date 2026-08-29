import { useState, useEffect, useRef } from 'react';
import {
  View,
  Text,
  TextInput,
  Pressable,
  ScrollView,
  KeyboardAvoidingView,
  Platform,
  Alert,
} from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';
import { router, useLocalSearchParams } from 'expo-router';
import { cssInterop } from 'nativewind';
import {
  ArrowLeftIcon,
  Trash2Icon,
  PaletteIcon,
  CheckIcon,
} from 'lucide-react-native';
import { useTheme } from '@/src/hooks';
import type { Note } from '@/src/lib/notesStore';
import {
  getNoteById,
  createNote,
  updateNote,
  deleteNote,
  loadSettings,
  NOTE_COLORS,
} from '@/src/lib/notesStore';

cssInterop(ArrowLeftIcon, {
  className: { target: 'style', nativeStyleToProp: { color: true } },
});
cssInterop(Trash2Icon, {
  className: { target: 'style', nativeStyleToProp: { color: true } },
});
cssInterop(PaletteIcon, {
  className: { target: 'style', nativeStyleToProp: { color: true } },
});
cssInterop(CheckIcon, {
  className: { target: 'style', nativeStyleToProp: { color: true } },
});

export default function NoteEditorScreen() {
  const { id } = useLocalSearchParams<{ id: string }>();
  const { isDark } = useTheme();
  const isNew = id === 'new';

  const [note, setNote] = useState<Note | null>(null);
  const [title, setTitle] = useState('');
  const [content, setContent] = useState('');
  const [selectedColor, setSelectedColor] = useState(NOTE_COLORS[0]);
  const [showColors, setShowColors] = useState(false);
  const [saving, setSaving] = useState(false);
  const [loaded, setLoaded] = useState(false);

  const titleRef = useRef<TextInput>(null);
  const contentRef = useRef<TextInput>(null);

  useEffect(() => {
    const load = async () => {
      if (isNew) {
        const settings = await loadSettings();
        setSelectedColor(settings.defaultNoteColor);
        setLoaded(true);
        setTimeout(() => titleRef.current?.focus(), 300);
      } else {
        const existing = await getNoteById(id!);
        if (existing) {
          setNote(existing);
          setTitle(existing.title);
          setContent(existing.content);
          setSelectedColor(existing.color);
        }
        setLoaded(true);
      }
    };
    load();
  }, [id, isNew]);

  const handleSave = async () => {
    if (saving) return;
    setSaving(true);

    try {
      if (isNew) {
        const created = await createNote(title, content, selectedColor);
        setNote(created);
        router.back();
      } else if (note) {
        await updateNote(note.id, {
          title,
          content,
          color: selectedColor,
        });
        router.back();
      }
    } catch {
      Alert.alert('Error', 'Failed to save note.');
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = () => {
    if (!note) return;
    Alert.alert(
      'Delete Note',
      `Permanently delete "${note.title || 'Untitled'}"?`,
      [
        { text: 'Cancel', style: 'cancel' },
        {
          text: 'Delete',
          style: 'destructive',
          onPress: async () => {
            await deleteNote(note.id);
            router.back();
          },
        },
      ],
    );
  };

  const hasChanges = () => {
    if (isNew) return title.trim() !== '' || content.trim() !== '';
    if (!note) return false;
    return title !== note.title || content !== note.content || selectedColor !== note.color;
  };

  if (!loaded) {
    return (
      <SafeAreaView edges={['top']} className="flex-1 bg-background">
        <View className="flex-1 items-center justify-center">
          <Text className="text-muted-foreground">Loading...</Text>
        </View>
      </SafeAreaView>
    );
  }

  const bgColor = isDark ? '#1A1A1A' : selectedColor;

  return (
    <SafeAreaView edges={['top']} className="flex-1" style={{ backgroundColor: bgColor }}>
      <KeyboardAvoidingView
        className="flex-1"
        behavior={Platform.OS === 'ios' ? 'padding' : undefined}
      >
        {/* Top bar */}
        <View className="flex-row items-center justify-between px-3 py-2">
          <Pressable
            className="w-10 h-10 rounded-full items-center justify-center active:opacity-50"
            onPress={() => {
              if (hasChanges()) {
                Alert.alert(
                  'Discard Changes?',
                  'You have unsaved changes.',
                  [
                    { text: 'Keep Editing', style: 'cancel' },
                    {
                      text: 'Discard',
                      style: 'destructive',
                      onPress: () => router.back(),
                    },
                  ],
                );
              } else {
                router.back();
              }
            }}
          >
            <ArrowLeftIcon size={22} className="text-foreground" />
          </Pressable>

          <View className="flex-row items-center gap-2">
            <Pressable
              className="w-10 h-10 rounded-full items-center justify-center active:opacity-50"
              onPress={() => setShowColors(!showColors)}
            >
              <PaletteIcon size={20} className="text-muted-foreground" />
            </Pressable>
            {!isNew && (
              <Pressable
                className="w-10 h-10 rounded-full items-center justify-center active:opacity-50"
                onPress={handleDelete}
              >
                <Trash2Icon size={20} className="text-destructive" />
              </Pressable>
            )}
            <Pressable
              className="flex-row items-center gap-1 bg-foreground rounded-full px-4 py-2 active:opacity-70"
              onPress={handleSave}
              disabled={saving}
            >
              <CheckIcon size={16} className="text-background" />
              <Text className="text-background text-sm font-semibold">
                {saving ? 'Saving...' : 'Save'}
              </Text>
            </Pressable>
          </View>
        </View>

        {/* Color picker */}
        {showColors && (
          <View className="px-4 pb-3">
            <ScrollView horizontal showsHorizontalScrollIndicator={false}>
              <View className="flex-row gap-2">
                {NOTE_COLORS.map((color) => (
                  <Pressable
                    key={color}
                    className={`w-8 h-8 rounded-full border-2 active:scale-90 ${
                      selectedColor === color
                        ? 'border-foreground'
                        : 'border-transparent'
                    }`}
                    style={{ backgroundColor: color }}
                    onPress={() => setSelectedColor(color)}
                  />
                ))}
              </View>
            </ScrollView>
          </View>
        )}

        {/* Editor */}
        <ScrollView
          className="flex-1 px-5"
          keyboardShouldPersistTaps="handled"
          contentContainerStyle={{ paddingBottom: 40 }}
        >
          <TextInput
            ref={titleRef}
            className="text-2xl font-extrabold tracking-tight text-foreground mb-3"
            placeholder="Title"
            placeholderTextColor={isDark ? '#666' : '#BBBBBB'}
            value={title}
            onChangeText={setTitle}
            multiline
            textAlignVertical="top"
          />
          <TextInput
            ref={contentRef}
            className="text-base text-foreground leading-6"
            placeholder="Start writing..."
            placeholderTextColor={isDark ? '#555' : '#CCCCCC'}
            value={content}
            onChangeText={setContent}
            multiline
            textAlignVertical="top"
            style={{ minHeight: 200 }}
          />
        </ScrollView>

        {/* Bottom info bar */}
        <View className="px-5 py-3 flex-row items-center justify-between">
          <Text className="text-xs text-muted-foreground">
            {isNew
              ? 'New note'
              : note
                ? `Edited ${new Date(note.updatedAt).toLocaleDateString()}`
                : ''}
          </Text>
          <Text className="text-xs text-muted-foreground">
            {content.length} characters
          </Text>
        </View>
      </KeyboardAvoidingView>
    </SafeAreaView>
  );
}
