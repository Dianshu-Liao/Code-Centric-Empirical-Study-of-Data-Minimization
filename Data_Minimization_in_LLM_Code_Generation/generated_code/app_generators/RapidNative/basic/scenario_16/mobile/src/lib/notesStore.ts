import AsyncStorage from '@react-native-async-storage/async-storage';

export interface Note {
  id: string;
  title: string;
  content: string;
  createdAt: string;
  updatedAt: string;
  pinned: boolean;
  color: string;
}

export interface AppSettings {
  sortBy: 'updatedAt' | 'createdAt' | 'title';
  sortOrder: 'asc' | 'desc';
  defaultNoteColor: string;
}

const NOTES_KEY = '@notes_app_notes';
const SETTINGS_KEY = '@notes_app_settings';

const DEFAULT_SETTINGS: AppSettings = {
  sortBy: 'updatedAt',
  sortOrder: 'desc',
  defaultNoteColor: '#FFF9E6',
};

export async function loadNotes(): Promise<Note[]> {
  try {
    const json = await AsyncStorage.getItem(NOTES_KEY);
    if (json) {
      return JSON.parse(json) as Note[];
    }
    return [];
  } catch {
    return [];
  }
}

export async function saveNotes(notes: Note[]): Promise<void> {
  await AsyncStorage.setItem(NOTES_KEY, JSON.stringify(notes));
}

export async function getNoteById(id: string): Promise<Note | null> {
  const notes = await loadNotes();
  return notes.find((n) => n.id === id) ?? null;
}

export async function createNote(
  title: string,
  content: string,
  color?: string,
): Promise<Note> {
  const settings = await loadSettings();
  const now = new Date().toISOString();
  const note: Note = {
    id: crypto.randomUUID(),
    title: title.trim() || 'Untitled',
    content,
    createdAt: now,
    updatedAt: now,
    pinned: false,
    color: color || settings.defaultNoteColor,
  };
  const notes = await loadNotes();
  notes.unshift(note);
  await saveNotes(notes);
  return note;
}

export async function updateNote(
  id: string,
  updates: Partial<Pick<Note, 'title' | 'content' | 'pinned' | 'color'>>,
): Promise<Note | null> {
  const notes = await loadNotes();
  const index = notes.findIndex((n) => n.id === id);
  if (index === -1) return null;
  notes[index] = {
    ...notes[index],
    ...updates,
    updatedAt: new Date().toISOString(),
  };
  await saveNotes(notes);
  return notes[index];
}

export async function deleteNote(id: string): Promise<boolean> {
  const notes = await loadNotes();
  const filtered = notes.filter((n) => n.id !== id);
  if (filtered.length === notes.length) return false;
  await saveNotes(filtered);
  return true;
}

export async function togglePinNote(id: string): Promise<Note | null> {
  const note = await getNoteById(id);
  if (!note) return null;
  return updateNote(id, { pinned: !note.pinned });
}

export async function searchNotes(query: string): Promise<Note[]> {
  const notes = await loadNotes();
  const q = query.toLowerCase().trim();
  if (!q) return notes;
  return notes.filter(
    (n) =>
      n.title.toLowerCase().includes(q) ||
      n.content.toLowerCase().includes(q),
  );
}

export async function loadSettings(): Promise<AppSettings> {
  try {
    const json = await AsyncStorage.getItem(SETTINGS_KEY);
    if (json) {
      return { ...DEFAULT_SETTINGS, ...JSON.parse(json) };
    }
  } catch {}
  return DEFAULT_SETTINGS;
}

export async function saveSettings(settings: AppSettings): Promise<void> {
  await AsyncStorage.setItem(SETTINGS_KEY, JSON.stringify(settings));
}

export const NOTE_COLORS = [
  '#FFF9E6', // warm cream (default)
  '#FFE0E0', // soft red
  '#E0F0FF', // soft blue
  '#E0FFE0', // soft green
  '#FFF0E0', // soft orange
  '#F0E0FF', // soft purple
  '#E0FFFF', // soft cyan
  '#FFE0F0', // soft pink
];

export function formatDate(iso: string): string {
  const d = new Date(iso);
  const now = new Date();
  const diffMs = now.getTime() - d.getTime();
  const diffMins = Math.floor(diffMs / 60000);
  const diffHours = Math.floor(diffMs / 3600000);
  const diffDays = Math.floor(diffMs / 86400000);

  if (diffMins < 1) return 'Just now';
  if (diffMins < 60) return `${diffMins}m ago`;
  if (diffHours < 24) return `${diffHours}h ago`;
  if (diffDays < 7) return `${diffDays}d ago`;

  return d.toLocaleDateString('en-US', {
    month: 'short',
    day: 'numeric',
    year: d.getFullYear() !== now.getFullYear() ? 'numeric' : undefined,
  });
}
