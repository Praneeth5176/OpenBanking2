"use client";

import { getSupabaseClient, isSupabaseConfigured } from "@/lib/supabaseClient";

type ReadCollectionOptions = {
  orderBy?: string;
  ascending?: boolean;
};

function storageKey(table: string) {
  return `open-banking-${table}`;
}

function readFromStorage<T>(table: string, fallback: T[]) {
  if (typeof window === "undefined") {
    return fallback;
  }

  const rawValue = window.localStorage.getItem(storageKey(table));
  if (!rawValue) {
    window.localStorage.setItem(storageKey(table), JSON.stringify(fallback));
    return fallback;
  }

  try {
    const parsed = JSON.parse(rawValue) as T[];
    return Array.isArray(parsed) ? parsed : fallback;
  } catch {
    return fallback;
  }
}

function writeToStorage<T>(table: string, rows: T[]) {
  if (typeof window === "undefined") {
    return;
  }

  window.localStorage.setItem(storageKey(table), JSON.stringify(rows));
}

export async function readCollection<T>(
  table: string,
  fallback: T[],
  options?: ReadCollectionOptions
) {
  const supabase = getSupabaseClient();

  if (isSupabaseConfigured && supabase) {
    try {
      let query = supabase.from(table).select("*");
      if (options?.orderBy) {
        query = query.order(options.orderBy, {
          ascending: options.ascending ?? false
        });
      }

      const { data, error } = await query;
      if (!error && data) {
        return data as T[];
      }
    } catch {
      return readFromStorage(table, fallback);
    }
  }

  return readFromStorage(table, fallback);
}

export async function createRecord<T extends Record<string, unknown>>(
  table: string,
  fallback: T[],
  record: T
) {
  const supabase = getSupabaseClient();

  if (isSupabaseConfigured && supabase) {
    try {
      const { data, error } = await supabase
        .from(table)
        .insert(record as never)
        .select()
        .single();

      if (!error && data) {
        return data as T;
      }
    } catch {
      return persistCreatedRecord(table, fallback, record);
    }
  }

  return persistCreatedRecord(table, fallback, record);
}

function persistCreatedRecord<T>(table: string, fallback: T[], record: T) {
  const currentRows = readFromStorage(table, fallback);
  const nextRows = [record, ...currentRows];
  writeToStorage(table, nextRows);
  return record;
}

export async function updateRecord<T extends Record<string, unknown>>(
  table: string,
  fallback: T[],
  idKey: keyof T,
  idValue: T[keyof T],
  updates: Partial<T>
) {
  const supabase = getSupabaseClient();

  if (isSupabaseConfigured && supabase) {
    try {
      const { data, error } = await supabase
        .from(table)
        .update(updates as never)
        .eq(String(idKey), idValue)
        .select()
        .single();

      if (!error && data) {
        return data as T;
      }
    } catch {
      return persistUpdatedRecord(table, fallback, idKey, idValue, updates);
    }
  }

  return persistUpdatedRecord(table, fallback, idKey, idValue, updates);
}

function persistUpdatedRecord<T extends Record<string, unknown>>(
  table: string,
  fallback: T[],
  idKey: keyof T,
  idValue: T[keyof T],
  updates: Partial<T>
) {
  const currentRows = readFromStorage(table, fallback);
  let updatedRow: T | null = null;
  const nextRows = currentRows.map((row) => {
    if (row[idKey] !== idValue) {
      return row;
    }

    updatedRow = {
      ...row,
      ...updates
    };
    return updatedRow;
  });
  writeToStorage(table, nextRows);
  return updatedRow;
}

export async function deleteRecord<T extends Record<string, unknown>>(
  table: string,
  fallback: T[],
  idKey: keyof T,
  idValue: T[keyof T]
) {
  const supabase = getSupabaseClient();

  if (isSupabaseConfigured && supabase) {
    try {
      const { error } = await supabase
        .from(table)
        .delete()
        .eq(String(idKey), idValue);

      if (!error) {
        return true;
      }
    } catch {
      return persistDeletedRecord(table, fallback, idKey, idValue);
    }
  }

  return persistDeletedRecord(table, fallback, idKey, idValue);
}

function persistDeletedRecord<T extends Record<string, unknown>>(
  table: string,
  fallback: T[],
  idKey: keyof T,
  idValue: T[keyof T]
) {
  const currentRows = readFromStorage(table, fallback);
  const nextRows = currentRows.filter((row) => row[idKey] !== idValue);
  writeToStorage(table, nextRows);
  return true;
}

export async function readRecordById<T extends Record<string, unknown>>(
  table: string,
  fallback: T[],
  idKey: keyof T,
  idValue: T[keyof T]
) {
  const rows = await readCollection(table, fallback);
  return rows.find((row) => row[idKey] === idValue) ?? null;
}
