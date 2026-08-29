import { useState, useCallback } from 'react';
import { View, Text, FlatList, Pressable, RefreshControl } from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';
import { router } from 'expo-router';
import { useApp, useAuth, useTheme } from '@/src/hooks';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { ShieldIcon, PlusIcon, ChevronRightIcon, LockIcon, Trash2Icon, ArrowLeftIcon, LogOutIcon } from 'lucide-react-native';
import { cssInterop } from 'nativewind';

cssInterop(ShieldIcon, { className: { target: 'style', nativeStyleToProp: { color: true } } });
cssInterop(PlusIcon, { className: { target: 'style', nativeStyleToProp: { color: true } } });
cssInterop(ChevronRightIcon, { className: { target: 'style', nativeStyleToProp: { color: true } } });
cssInterop(LockIcon, { className: { target: 'style', nativeStyleToProp: { color: true } } });
cssInterop(Trash2Icon, { className: { target: 'style', nativeStyleToProp: { color: true } } });
cssInterop(ArrowLeftIcon, { className: { target: 'style', nativeStyleToProp: { color: true } } });
cssInterop(LogOutIcon, { className: { target: 'style', nativeStyleToProp: { color: true } } });

function formatDate(dateStr: string): string {
  const d = new Date(dateStr);
  const now = new Date();
  const diffMs = now.getTime() - d.getTime();
  const diffMins = Math.floor(diffMs / 60000);
  const diffHours = Math.floor(diffMs / 3600000);
  const diffDays = Math.floor(diffMs / 86400000);

  if (diffMins < 1) return 'Just now';
  if (diffMins < 60) return `${diffMins}m ago`;
  if (diffHours < 24) return `${diffHours}h ago`;
  if (diffDays < 7) return `${diffDays}d ago`;
  return d.toLocaleDateString('en-US', { month: 'short', day: 'numeric' });
}

export default function NotesListScreen() {
  const { client } = useApp();
  const { user, signOut } = useAuth();
  const { isDark } = useTheme();
  const queryClient = useQueryClient();

  const { data: notes, isLoading, isFetching, refetch } = useQuery({
    queryKey: ['notes', user?.id],
    queryFn: async () => {
      const { data, error } = await client
        .from('notes')
        .select('*')
        .eq('user_id', user?.id)
        .order('updated_at', { ascending: false })
        .limit(50);
      if (error) throw error;
      return data ?? [];
    },
    enabled: !!user?.id,
  });

  const deleteNote = useMutation({
    mutationFn: async (id: string) => {
      const { error } = await client.from('notes').delete().eq('id', id);
      if (error) throw error;
    },
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['notes'] }),
  });

  const createNote = useMutation({
    mutationFn: async () => {
      const now = new Date().toISOString();
      const { data, error } = await client.from('notes').insert({
        id: crypto.randomUUID(),
        user_id: user!.id,
        title: 'New Secure Note',
        content: '',
        created_at: now,
        updated_at: now,
      });
      if (error) throw error;
      return data;
    },
    onSuccess: (data: any) => {
      queryClient.invalidateQueries({ queryKey: ['notes'] });
      if (data && data[0]?.id) {
        router.push(`/notes/${data[0].id}`);
      }
    },
  });

  const handleDelete = useCallback((id: string, title: string) => {
    deleteNote.mutate(id);
  }, [deleteNote]);

  const handleSignOut = async () => {
    await signOut.mutateAsync();
    router.replace('/(auth)/login');
  };

  const renderNote = ({ item }: { item: any }) => (
    <Pressable
      onPress={() => router.push(`/notes/${item.id}`)}
      className="bg-card rounded-2xl p-4 mb-3 active:scale-[0.98] flex-row items-center gap-3"
    >
      <View className="w-10 h-10 rounded-xl bg-primary/10 items-center justify-center">
        <LockIcon size={18} className="text-primary" />
      </View>
      <View className="flex-1 min-w-0">
        <Text className="text-foreground font-semibold text-base" numberOfLines={1}>
          {item.title}
        </Text>
        <View className="flex-row items-center gap-2 mt-0.5">
          <Text className="text-muted-foreground text-xs">
            {item.content ? `${item.content.split('\n')[0].substring(0, 40)}${item.content.length > 40 ? '...' : ''}` : 'No content'}
          </Text>
        </View>
        <Text className="text-muted-foreground text-[11px] mt-1">{formatDate(item.updated_at)}</Text>
      </View>
      <View className="flex-row items-center gap-1">
        <Pressable
          onPress={(e) => {
            e.stopPropagation?.();
            handleDelete(item.id, item.title);
          }}
          className="w-8 h-8 rounded-full items-center justify-center active:bg-destructive/10"
        >
          <Trash2Icon size={16} className="text-muted-foreground" />
        </Pressable>
        <ChevronRightIcon size={18} className="text-muted-foreground" />
      </View>
    </Pressable>
  );

  const renderEmpty = () => (
    <View className="items-center justify-center py-20 px-6">
      <View className="w-20 h-20 rounded-full bg-primary/10 items-center justify-center mb-5">
        <ShieldIcon size={32} className="text-primary" />
      </View>
      <Text className="text-foreground text-lg font-semibold mb-2">No notes yet</Text>
      <Text className="text-muted-foreground text-sm text-center mb-6">
        Your vault is empty. Tap the button below to create your first secure note.
      </Text>
      <Pressable
        onPress={() => createNote.mutate()}
        disabled={createNote.isPending}
        className="bg-primary rounded-xl py-3 px-6 active:scale-[0.97]"
      >
        <Text className="text-primary-foreground font-semibold">
          {createNote.isPending ? 'Creating...' : 'Create First Note'}
        </Text>
      </Pressable>
    </View>
  );

  return (
    <SafeAreaView edges={['top']} className="flex-1 bg-background">
      {/* Header */}
      <View className="flex-row items-center justify-between px-5 pt-3 pb-4">
        <View className="flex-row items-center gap-3">
          <Pressable onPress={() => router.back()} className="w-9 h-9 rounded-full bg-card items-center justify-center active:opacity-60">
            <ArrowLeftIcon size={18} className="text-muted-foreground" />
          </Pressable>
          <View>
            <Text className="text-muted-foreground text-[11px] uppercase tracking-[2px]">Private Vault</Text>
            <Text className="text-foreground text-xl font-bold tracking-tight">My Notes</Text>
          </View>
        </View>
        <View className="flex-row items-center gap-2">
          <Pressable onPress={handleSignOut} className="w-9 h-9 rounded-full bg-card items-center justify-center active:opacity-60">
            <LogOutIcon size={16} className="text-muted-foreground" />
          </Pressable>
        </View>
      </View>

      {/* List */}
      <FlatList
        data={notes}
        keyExtractor={(item) => String(item.id)}
        renderItem={renderNote}
        ListEmptyComponent={!isLoading ? renderEmpty : null}
        contentContainerStyle={{ paddingHorizontal: 20, paddingBottom: 120, flexGrow: 1 }}
        refreshControl={
          <RefreshControl
            refreshing={isFetching}
            onRefresh={refetch}
            tintColor={isDark ? '#06b6d4' : '#0891b2'}
          />
        }
      />

      {/* Floating add button */}
      <View
        style={{
          position: 'absolute',
          bottom: 32,
          left: 20,
          right: 20,
        }}
      >
        <Pressable
          onPress={() => createNote.mutate()}
          disabled={createNote.isPending}
          className="bg-primary rounded-2xl py-4 items-center flex-row justify-center gap-2 active:scale-[0.97]"
          style={{
            shadowColor: '#06b6d4',
            shadowOpacity: 0.35,
            shadowRadius: 12,
            shadowOffset: { width: 0, height: 4 },
            elevation: 8,
          }}
        >
          <PlusIcon size={20} className="text-primary-foreground" />
          <Text className="text-primary-foreground font-bold text-base">
            {createNote.isPending ? 'Creating...' : 'New Secure Note'}
          </Text>
        </Pressable>
      </View>
    </SafeAreaView>
  );
}
