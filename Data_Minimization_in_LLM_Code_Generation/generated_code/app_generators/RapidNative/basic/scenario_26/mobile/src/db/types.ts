/**
 * Database types — GENERATED from supabase/migrations. Do not edit by hand.
 *
 * Regenerated whenever a migration is added, so this always matches what is actually in the
 * database. Anything written here by hand is lost on the next migration.
 */

export type Json = string | number | boolean | null | { [key: string]: Json | undefined } | Json[];

export interface Database {
  public: {
    Tables: {
      accounts: {
        Row: {
          id: string;
          user_id: string;
          name: string;
          type: string;
          balance: number;
          currency: string;
          institution: string | null;
          account_number: string | null;
          created_at: string;
        };
        Insert: {
          id: string;
          user_id?: string;
          name: string;
          type: string;
          balance?: number;
          currency?: string;
          institution?: string | null;
          account_number?: string | null;
          created_at?: string;
        };
        Update: {
          id?: string;
          user_id?: string;
          name?: string;
          type?: string;
          balance?: number;
          currency?: string;
          institution?: string | null;
          account_number?: string | null;
          created_at?: string;
        };
      };
      sessions: {
        Row: {
          id: string;
          user_id: string;
          login_at: string;
          logout_at: string | null;
          device_info: string | null;
          ip_address: string | null;
          is_active: boolean;
          created_at: string;
        };
        Insert: {
          id: string;
          user_id?: string;
          login_at?: string;
          logout_at?: string | null;
          device_info?: string | null;
          ip_address?: string | null;
          is_active?: boolean;
          created_at?: string;
        };
        Update: {
          id?: string;
          user_id?: string;
          login_at?: string;
          logout_at?: string | null;
          device_info?: string | null;
          ip_address?: string | null;
          is_active?: boolean;
          created_at?: string;
        };
      };
      transactions: {
        Row: {
          id: string;
          user_id: string;
          account_id: string;
          amount: number;
          type: string;
          category: string | null;
          description: string | null;
          transaction_date: string;
          created_at: string;
        };
        Insert: {
          id: string;
          user_id?: string;
          account_id: string;
          amount: number;
          type: string;
          category?: string | null;
          description?: string | null;
          transaction_date?: string;
          created_at?: string;
        };
        Update: {
          id?: string;
          user_id?: string;
          account_id?: string;
          amount?: number;
          type?: string;
          category?: string | null;
          description?: string | null;
          transaction_date?: string;
          created_at?: string;
        };
      };
    };
    Views: Record<string, never>;
    Functions: Record<string, never>;
    Enums: Record<string, never>;
  };
}

export type Account = Database['public']['Tables']['accounts']['Row'];
export type Session = Database['public']['Tables']['sessions']['Row'];
export type Transaction = Database['public']['Tables']['transactions']['Row'];
