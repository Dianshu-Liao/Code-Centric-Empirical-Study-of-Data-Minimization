import { useState, useEffect, useRef } from 'react';
import { View, Text, TextInput, Pressable, ScrollView, KeyboardAvoidingView, Platform, ActivityIndicator } from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';
import { router, useLocalSearchParams } from 'expo-router';
import { useApp, useAuth, useTheme } from '@/src/hooks';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { ArrowLeftIcon, SaveIcon, LockIcon, Trash2Icon, CheckIcon } from 'lucide-react-native';
import { cssInterop } from 'nativewind';

cssInterop(ArrowLeftIcon, { className: { target: 'style', nativeStyleToProp: { color: true } } });
cssInterop(SaveIcon, { className: { target: 'style', nativeStyleToProp: { color: true } } });
cssInterop(LockIcon, { className: { target: 'style', nativeStyleToProp: { color: true } } });
cssInterop(Trash2Icon, { className: { target: 'style', nativeStyleToProp: { color: true } } });
cssInterop(CheckIcon, { className: { target: 'style', nativeStyleToProp: { color: true } } });

export default function NoteDetailScreen() {
  const { noteId } = useLocalSearchParams<{ noteId: string }>();
  const { client } = useApp();
  const { user } = useAuth();
  const { isDark } = useTheme();
  const queryClient = useQueryClient();

  const [title, setTitle] = useState('');
  const [content, setContent] = useState('');
  const [isDirty, setIsDirty] = useState(false);
  const [saveStatus, setSaveStatus] = useState<'idle' | 'saving' | 'saved'>('idle');
  const saveTimerRef = useRef<ReturnType<typeof setTimeout> | null>(null);

  const { data: note, isLoading, error } = useQuery({
    queryKey: ['note', noteId],
    queryFn: async () => {
      const { data, error } = await client
        .from('notes')
        .select('*')
        .eq('id', noteId)
        .single();
      if (error) throw error;
      return data;
    },
    enabled: !!noteId,
  });

  useEffect(() => {
    if (note) {
      setTitle(note.title || '');
      setContent(note.content || '');
      setIsDirty(false);
    }
  }, [note]);

  const updateNote = useMutation({
    mutationFn: async ({ t, c }: { t: string; c: string }) => {
      const { error } = await client
        .from('notes')
        .update({ title: t, content: c })
        .eq('id', noteId);
      if (error) throw error;
    },
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['notes'] });
      queryClient.invalidateQueries({ queryKey: ['note', noteId] });
      setSaveStatus('saved');
      setIsDirty(false);
      if (saveTimerRef.current) clearTimeout(saveTimerRef.current);
      saveTimerRef.current = setTimeout(() => setSaveStatus('idle'), 2000);
    },
    onError: () => {
      setSaveStatus('idle');
    },
  });

  const deleteNote = useMutation({
    mutationFn: async () => {
      const { error } = await client.from('notes').delete().eq('id', noteId);
      if (error) throw error;
    },
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['notes'] });
      router.back();
    },
  });

  const handleSave = () => {
    if (!isDirty) return;
    setSaveStatus('saving');
    updateNote.mutate({ t: title.trim() || 'Untitled', c: content });
  };

  const handleTitleChange = (t: string) => {
    setTitle(t);
    setIsDirty(true);
  };

  const handleContentChange = (c: string) => {
    setContent(c);
    setIsDirty(true);
  };

  const handleDelete = () => {
    deleteNote.mutate();
  };

  if (isLoading) {
    return (
      <SafeAreaView edges={['top']} className="flex-1 bg-background items-center justify-center">
        <ActivityIndicator size="large" color="#06b6d4" />
      </SafeAreaView>
    );
  }

  if (error || !note) {
    return (
      <SafeAreaView edges={['top']} className="flex-1 bg-background items-center justify-center px-6">
        <LockIcon size={40} className="text-muted-foreground mb-3" />
        <Text className="text-muted-foreground text-base text-center">Note not found</Text>
        <Pressable onPress={() => router.back()} className="mt-5 bg-card rounded-xl px-6 py-3 active:scale-[0.97]">
          <Text className="text-primary font-semibold">Go back</Text>
        </Pressable>
      </SafeAreaView>
    );
  }

  return (
    <SafeAreaView edges={['top']} className="flex-1 bg-background">
      <KeyboardAvoidingView behavior={Platform.OS === 'ios' ? 'padding' : 'height'} className="flex-1">
        {/* Header */}
        <View className="flex-row items-center justify-between px-5 pt-3 pb-3">
          <View className="flex-row items-center gap-3">
            <Pressable
              onPress={() => {
                handleSave();
                router.back();
              }}
              className="w-9 h-9 rounded-full bg-card items-center justify-center active:opacity-60"
            >
              <ArrowLeftIcon size={18} className="text-muted-foreground" />
            </Pressable>
            <View className="flex-row items-center gap-2">
              <LockIcon size={14} className="text-primary" />
              <Text className="text-muted-foreground text-xs uppercase tracking-[1px]">Encrypted note</Text>
            </View>
          </View>
          <View className="flex-row items-center gap-2">
            {/* Save indicator */}
            {saveStatus === 'saved' && (
              <View className="flex-row items-center gap-1 bg-green-500/10 rounded-full px-2.5 py-1">
                <CheckIcon size={12} className="text-green-400" />
                <Text className="text-green-400 text-xs font-medium">Saved</Text>
              </View>
            )}
            {saveStatus === 'saving' && (
              <Text className="text-muted-foreground text-xs">Saving...</Text>
            )}

            {/* Save button */}
            <Pressable
              onPress={handleSave}
              disabled={!isDirty || saveStatus === 'saving'}
              className={`w-9 h-9 rounded-full items-center justify-center active:scale-[0.95] ${
                isDirty ? 'bg-primary' : 'bg-card'
              }`}
            >
              <SaveIcon size={16} className={isDirty ? 'text-primary-foreground' : 'text-muted-foreground'} />
            </Pressable>

            {/* Delete */}
            <Pressable
              onPress={handleDelete}
              disabled={deleteNote.isPending}
              className="w-9 h-9 rounded-full bg-card items-center justify-center active:bg-destructive/10"
            >
              <Trash2Icon size={16} className="text-muted-foreground" />
            </Pressable>
          </View>
        </View>

        {/* Editor */}
        <ScrollView
          className="flex-1 px-5"
          keyboardShouldPersistTaps="handled"
          contentContainerStyle={{ paddingBottom: 40 }}
        >
          <TextInput
            className="text-foreground text-2xl font-bold tracking-tight mb-4"
            placeholder="Note title"
            placeholderTextColor="#6b7280"
            value={title}
            onChangeText={handleTitleChange}
            autoFocus={!note?.title || note.title === 'New Secure Note'}
          />

          <View className="h-px bg-border mb-5" />

          <TextInput
            className="text-foreground text-base leading-6 min-h-[300px]"
            placeholder="Type your secure note here..."
            placeholderTextColor="#6b7280"
            value={content}
            onChangeText={handleContentChange}
            multiline
            textAlignVertical="top"
          />

          {/* Metadata */}
          <View className="mt-10 pt-5 border-t border-border">
            <Text className="text-muted-foreground text-[11px] uppercase tracking-[2px] mb-2">Note Info</Text>
            <View className="bg-card rounded-xl p-4 gap-2">
              <View className="flex-row justify-between">
                <Text className="text-muted-foreground text-sm">Created</Text>
                <Text className="text-foreground text-sm">
                  {new Date(note.created_at).toLocaleDateString('en-US', {
                    month: 'short',
                    day: 'numeric',
                    year: 'numeric',
                    hour: 'numeric',
                    minute: '2-digit',
                  })}
                </Text>
              </View>
              <View className="flex-row justify-between">
                <Text className="text-muted-foreground text-sm">Last modified</Text>
                <Text className="text-foreground text-sm">
                  {new Date(note.updated_at).toLocaleDateString('en-US', {
                    month: 'short',
                    day: 'numeric',
                    year: 'numeric',
                    hour: 'numeric',
                    minute: '2-digit',
                  })}
                </Text>
              </View>
            </View>
          </View>
        </ScrollView>
      </KeyboardAvoidingView>
    </SafeAreaView>
  );
}
