import { useState, useCallback } from 'react';
import {
  View,
  Text,
  FlatList,
  Pressable,
  TextInput,
  RefreshControl,
  Alert,
} from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';
import { useFocusEffect } from 'expo-router';
import { router } from 'expo-router';
import { cssInterop } from 'nativewind';
import {
  SearchIcon,
  PlusIcon,
  SettingsIcon,
  PinIcon,
  PinOffIcon,
  StickyNoteIcon,
} from 'lucide-react-native';
import { useTheme } from '@/src/hooks';
import type { Note } from '@/src/lib/notesStore';
import {
  loadNotes,
  deleteNote,
  togglePinNote,
  formatDate,
  NOTE_COLORS,
} from '@/src/lib/notesStore';

cssInterop(SearchIcon, {
  className: { target: 'style', nativeStyleToProp: { color: true } },
});
cssInterop(PlusIcon, {
  className: { target: 'style', nativeStyleToProp: { color: true } },
});
cssInterop(SettingsIcon, {
  className: { target: 'style', nativeStyleToProp: { color: true } },
});
cssInterop(PinIcon, {
  className: { target: 'style', nativeStyleToProp: { color: true } },
});
cssInterop(PinOffIcon, {
  className: { target: 'style', nativeStyleToProp: { color: true } },
});
cssInterop(StickyNoteIcon, {
  className: { target: 'style', nativeStyleToProp: { color: true } },
});

export default function NotesListScreen() {
  const { isDark } = useTheme();
  const [notes, setNotes] = useState<Note[]>([]);
  const [search, setSearch] = useState('');
  const [refreshing, setRefreshing] = useState(false);
  const [loading, setLoading] = useState(true);

  const fetchNotes = useCallback(async () => {
    const all = await loadNotes();
    setNotes(all);
    setLoading(false);
  }, []);

  useFocusEffect(
    useCallback(() => {
      fetchNotes();
    }, [fetchNotes]),
  );

  const onRefresh = useCallback(async () => {
    setRefreshing(true);
    await fetchNotes();
    setRefreshing(false);
  }, [fetchNotes]);

  const filtered = search.trim()
    ? notes.filter(
        (n) =>
          n.title.toLowerCase().includes(search.toLowerCase()) ||
          n.content.toLowerCase().includes(search.toLowerCase()),
      )
    : notes;

  const pinnedNotes = filtered.filter((n) => n.pinned);
  const unpinnedNotes = filtered.filter((n) => !n.pinned);

  const handleDelete = (note: Note) => {
    Alert.alert('Delete Note', `Delete "${note.title || 'Untitled'}"?`, [
      { text: 'Cancel', style: 'cancel' },
      {
        text: 'Delete',
        style: 'destructive',
        onPress: async () => {
          await deleteNote(note.id);
          await fetchNotes();
        },
      },
    ]);
  };

  const handleTogglePin = async (note: Note) => {
    await togglePinNote(note.id);
    await fetchNotes();
  };

  const renderNote = ({ item }: { item: Note }) => {
    const bgColor = item.color || NOTE_COLORS[0];
    const preview = item.content.replace(/\n/g, ' ').substring(0, 120);

    return (
      <Pressable
        className="active:scale-[0.98]"
        onPress={() => router.push(`/note/${item.id}`)}
        onLongPress={() => handleDelete(item)}
      >
        <View
          className="rounded-2xl p-4 mb-3"
          style={{ backgroundColor: isDark ? '#2A2A2A' : bgColor }}
        >
          <View className="flex-row items-start justify-between">
            <View className="flex-1 min-w-0 mr-2">
              <Text
                className="text-base font-semibold text-foreground"
                numberOfLines={1}
              >
                {item.title || 'Untitled'}
              </Text>
              {preview ? (
                <Text
                  className="text-sm text-muted-foreground mt-1"
                  numberOfLines={2}
                >
                  {preview}
                </Text>
              ) : null}
            </View>
            <Pressable
              className="w-8 h-8 items-center justify-center rounded-full active:opacity-50"
              onPress={() => handleTogglePin(item)}
              hitSlop={8}
            >
              {item.pinned ? (
                <PinIcon size={16} className="text-primary" />
              ) : (
                <PinOffIcon size={16} className="text-muted-foreground" />
              )}
            </Pressable>
          </View>
          <Text className="text-xs text-muted-foreground mt-3">
            {formatDate(item.updatedAt)}
          </Text>
        </View>
      </Pressable>
    );
  };

  const renderEmpty = () => {
    if (loading) return null;
    return (
      <View className="items-center justify-center py-20 px-5">
        <View className="w-20 h-20 rounded-full bg-primary/10 items-center justify-center mb-5">
          <StickyNoteIcon size={36} className="text-primary" />
        </View>
        <Text className="text-xl font-bold text-foreground mb-2">
          No Notes Yet
        </Text>
        <Text className="text-muted-foreground text-center text-sm leading-5">
          Tap the + button to create your first note
        </Text>
      </View>
    );
  };

  const renderSectionHeader = (title: string, count: number) => {
    if (count === 0) return null;
    return (
      <Text className="text-xs uppercase tracking-[2px] text-muted-foreground mb-2 mt-1">
        {title}
      </Text>
    );
  };

  const listData = [
    ...(pinnedNotes.length > 0
      ? [{ type: 'header' as const, key: 'pinned-header', title: 'Pinned', count: pinnedNotes.length }]
      : []),
    ...pinnedNotes.map((n) => ({ type: 'note' as const, key: n.id, ...n })),
    ...(pinnedNotes.length > 0 && unpinnedNotes.length > 0
      ? [{ type: 'header' as const, key: 'others-header', title: 'Others', count: unpinnedNotes.length }]
      : []),
    ...unpinnedNotes.map((n) => ({ type: 'note' as const, key: n.id, ...n })),
  ];

  return (
    <SafeAreaView edges={['top']} className="flex-1 bg-background">
      {/* Header */}
      <View className="px-5 pt-4 pb-2 flex-row items-center justify-between">
        <View>
          <Text className="text-xs uppercase tracking-[2px] text-muted-foreground">
            My Notes
          </Text>
          <Text className="text-3xl font-extrabold tracking-tight text-foreground">
            Notes
          </Text>
        </View>
        <Pressable
          className="w-10 h-10 rounded-full bg-muted items-center justify-center active:opacity-60"
          onPress={() => router.push('/settings')}
        >
          <SettingsIcon size={20} className="text-muted-foreground" />
        </Pressable>
      </View>

      {/* Search */}
      <View className="px-5 pb-3">
        <View className="flex-row items-center bg-card rounded-full px-4 h-11 gap-2.5">
          <SearchIcon size={18} className="text-muted-foreground" />
          <TextInput
            className="flex-1 text-foreground text-sm"
            placeholder="Search notes..."
            placeholderTextColor="#999"
            value={search}
            onChangeText={setSearch}
          />
        </View>
      </View>

      {/* Note count */}
      {notes.length > 0 && (
        <Text className="px-5 text-xs text-muted-foreground mb-1">
          {notes.length} note{notes.length !== 1 ? 's' : ''}
        </Text>
      )}

      {/* Notes list */}
      <FlatList
        data={listData}
        keyExtractor={(item) => item.key}
        renderItem={({ item }) => {
          if (item.type === 'header') {
            return renderSectionHeader(item.title, item.count);
          }
          return renderNote({ item: item as unknown as Note });
        }}
        contentContainerStyle={{ paddingHorizontal: 20, paddingBottom: 100 }}
        ListEmptyComponent={renderEmpty}
        refreshControl={
          <RefreshControl
            refreshing={refreshing}
            onRefresh={onRefresh}
            tintColor={isDark ? '#FAE27C' : '#B8860B'}
          />
        }
        showsVerticalScrollIndicator={false}
      />

      {/* FAB */}
      <Pressable
        className="absolute bottom-6 right-6 w-14 h-14 rounded-full bg-primary items-center justify-center active:scale-95"
        style={{
          shadowColor: '#000',
          shadowOpacity: 0.2,
          shadowRadius: 8,
          shadowOffset: { width: 0, height: 4 },
          elevation: 6,
        }}
        onPress={() => router.push('/note/new')}
      >
        <PlusIcon size={26} className="text-primary-foreground" />
      </Pressable>
    </SafeAreaView>
  );
}
