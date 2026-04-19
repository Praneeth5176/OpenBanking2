"use client";

import { useState } from "react";

type Column<T> = {
  key: keyof T | string;
  header: string;
  render?: (row: T) => React.ReactNode;
  className?: string;
  sortable?: boolean;
  sortValue?: (row: T) => string | number;
};

type FilterOption<T> = {
  key: keyof T;
  label: string;
  options: Array<{
    label: string;
    value: string;
  }>;
};

type DataTableProps<T extends Record<string, unknown>> = {
  columns: Array<Column<T>>;
  data: T[];
  filters?: Array<FilterOption<T>>;
  pageSize?: number;
  emptyState?: string;
  toolbarContent?: React.ReactNode;
  loading?: boolean;
  error?: string | null;
  onRetry?: () => void;
  title?: string;
  description?: string;
};

export function DataTable<T extends Record<string, unknown>>({
  columns,
  data,
  filters = [],
  pageSize = 5,
  emptyState = "No records found.",
  toolbarContent,
  loading = false,
  error = null,
  onRetry,
  title = "Data overview",
  description
}: DataTableProps<T>) {
  const [page, setPage] = useState(1);
  const [search, setSearch] = useState("");
  const [activeFilters, setActiveFilters] = useState<Record<string, string>>({});
  const [sortKey, setSortKey] = useState<string | null>(null);
  const [sortDirection, setSortDirection] = useState<"asc" | "desc">("asc");

  const normalizedSearch = search.trim().toLowerCase();
  const filteredData = data.filter((row) => {
    const matchesSearch =
      normalizedSearch.length === 0 ||
      Object.values(row).some((value) =>
        String(value).toLowerCase().includes(normalizedSearch)
      );

    const matchesFilters = filters.every((filter) => {
      const selected = activeFilters[String(filter.key)];
      if (!selected || selected === "ALL") {
        return true;
      }

      return String(row[filter.key]) === selected;
    });

    return matchesSearch && matchesFilters;
  });

  const sortedData = [...filteredData];
  if (sortKey) {
    const sortColumn = columns.find((column) => String(column.key) === sortKey);
    if (sortColumn) {
      sortedData.sort((leftRow, rightRow) => {
        const leftValue = sortColumn.sortValue
          ? sortColumn.sortValue(leftRow)
          : (leftRow[sortColumn.key as keyof T] as string | number | undefined);
        const rightValue = sortColumn.sortValue
          ? sortColumn.sortValue(rightRow)
          : (rightRow[
              sortColumn.key as keyof T
            ] as string | number | undefined);

        if (typeof leftValue === "number" && typeof rightValue === "number") {
          return sortDirection === "asc"
            ? leftValue - rightValue
            : rightValue - leftValue;
        }

        const leftText = String(leftValue ?? "");
        const rightText = String(rightValue ?? "");
        return sortDirection === "asc"
          ? leftText.localeCompare(rightText)
          : rightText.localeCompare(leftText);
      });
    }
  }

  const totalPages = Math.max(1, Math.ceil(sortedData.length / pageSize));
  const currentPage = Math.min(page, totalPages);
  const visibleRows = sortedData.slice(
    (currentPage - 1) * pageSize,
    currentPage * pageSize
  );

  const updateFilter = (key: string, value: string) => {
    setPage(1);
    setActiveFilters((current) => ({
      ...current,
      [key]: value
    }));
  };

  const toggleSort = (column: Column<T>) => {
    if (!column.sortable) {
      return;
    }

    const nextKey = String(column.key);
    setPage(1);
    if (sortKey !== nextKey) {
      setSortKey(nextKey);
      setSortDirection("asc");
      return;
    }

    setSortDirection((current) => (current === "asc" ? "desc" : "asc"));
  };

  return (
    <div className="rounded-[24px] border border-line bg-white p-5 dark:border-white/10 dark:bg-[#13201b] sm:p-6">
      <div className="flex flex-col gap-4 border-b border-line pb-5 lg:flex-row lg:items-end lg:justify-between">
        <div>
          <p className="text-xs uppercase tracking-[0.35em] text-accent">
            Table
          </p>
          <h3 className="mt-2 text-xl font-semibold dark:text-mist">{title}</h3>
          {description ? (
            <p className="mt-2 max-w-2xl text-sm text-ink/60 dark:text-mist/60">
              {description}
            </p>
          ) : null}
        </div>

        <div className="flex flex-col gap-3 sm:flex-row sm:flex-wrap sm:justify-end">
          <input
            type="search"
            value={search}
            onChange={(event) => {
              setPage(1);
              setSearch(event.target.value);
            }}
            placeholder="Search records"
            className="min-w-[220px] rounded-2xl border border-line bg-canvas px-4 py-3 text-sm outline-none ring-0 dark:border-white/10 dark:bg-white/5 dark:text-mist"
          />
          {filters.map((filter) => (
            <select
              key={String(filter.key)}
              value={activeFilters[String(filter.key)] ?? "ALL"}
              onChange={(event) =>
                updateFilter(String(filter.key), event.target.value)
              }
              className="rounded-2xl border border-line bg-canvas px-4 py-3 text-sm outline-none dark:border-white/10 dark:bg-white/5 dark:text-mist"
            >
              <option value="ALL">{filter.label}: All</option>
              {filter.options.map((option) => (
                <option key={option.value} value={option.value}>
                  {option.label}
                </option>
              ))}
            </select>
          ))}
          {toolbarContent}
        </div>
      </div>

      {error ? (
        <div className="mt-6 flex flex-col gap-3 rounded-[22px] border border-rose-200 bg-rose-50 p-4 text-sm text-rose-700 dark:border-rose-500/20 dark:bg-rose-500/10 dark:text-rose-200 sm:flex-row sm:items-center sm:justify-between">
          <p>{error}</p>
          {onRetry ? (
            <button
              type="button"
              className="rounded-full border border-rose-300 px-4 py-2 font-medium dark:border-rose-400/30"
              onClick={onRetry}
            >
              Retry
            </button>
          ) : null}
        </div>
      ) : null}

      <div className="mt-6 overflow-x-auto">
        <table className="min-w-full border-separate border-spacing-y-3">
          <thead>
            <tr>
              {columns.map((column) => (
                <th
                  key={String(column.key)}
                  className={[
                    "px-4 text-left text-xs font-semibold uppercase tracking-[0.25em] text-ink/45 dark:text-mist/45",
                    column.className ?? ""
                  ].join(" ")}
                >
                  {column.sortable ? (
                    <button
                      type="button"
                      className="inline-flex items-center gap-2 dark:text-mist"
                      onClick={() => toggleSort(column)}
                    >
                      {column.header}
                      <span className="text-[10px]">
                        {sortKey === String(column.key)
                          ? sortDirection === "asc"
                            ? "▲"
                            : "▼"
                          : "↕"}
                      </span>
                    </button>
                  ) : (
                    column.header
                  )}
                </th>
              ))}
            </tr>
          </thead>
          <tbody>
            {loading ? (
              Array.from({ length: Math.min(pageSize, 4) }).map((_, index) => (
                <tr key={`loading-${index}`} className="rounded-2xl">
                  {columns.map((column) => (
                    <td
                      key={`loading-cell-${String(column.key)}-${index}`}
                      className="bg-canvas px-4 py-4 first:rounded-l-2xl last:rounded-r-2xl dark:bg-white/5"
                    >
                      <div className="h-4 animate-pulse rounded-full bg-ink/10 dark:bg-white/10" />
                    </td>
                  ))}
                </tr>
              ))
            ) : visibleRows.length > 0 ? (
              visibleRows.map((row, index) => (
                <tr key={index} className="rounded-2xl">
                  {columns.map((column) => (
                    <td
                      key={String(column.key)}
                      className={[
                        "bg-canvas px-4 py-4 text-sm text-ink/80 first:rounded-l-2xl last:rounded-r-2xl dark:bg-white/5 dark:text-mist/80",
                        column.className ?? ""
                      ].join(" ")}
                    >
                      {column.render
                        ? column.render(row)
                        : String(row[column.key as keyof T] ?? "")}
                    </td>
                  ))}
                </tr>
              ))
            ) : (
              <tr>
                <td
                  colSpan={columns.length}
                  className="rounded-2xl bg-canvas px-4 py-12 text-center dark:bg-white/5"
                >
                  <div className="mx-auto max-w-sm space-y-2">
                    <p className="text-base font-medium text-ink dark:text-mist">
                      Nothing to show
                    </p>
                    <p className="text-sm text-ink/60 dark:text-mist/60">
                      {emptyState}
                    </p>
                  </div>
                </td>
              </tr>
            )}
          </tbody>
        </table>
      </div>

      <div className="mt-6 flex flex-col gap-3 border-t border-line pt-5 text-sm text-ink/60 dark:border-white/10 dark:text-mist/60 sm:flex-row sm:items-center sm:justify-between">
        <p>
          {loading
            ? "Loading records..."
            : `Showing ${visibleRows.length} of ${sortedData.length} records`}
        </p>
        <div className="flex items-center gap-2">
          <button
            type="button"
            className="rounded-full border border-line px-4 py-2 dark:border-white/10 disabled:cursor-not-allowed disabled:opacity-40"
            onClick={() => setPage((current) => Math.max(1, current - 1))}
            disabled={loading || currentPage === 1}
          >
            Previous
          </button>
          <span className="rounded-full bg-canvas px-4 py-2 dark:bg-white/5">
            Page {currentPage} of {totalPages}
          </span>
          <button
            type="button"
            className="rounded-full border border-line px-4 py-2 dark:border-white/10 disabled:cursor-not-allowed disabled:opacity-40"
            onClick={() =>
              setPage((current) => Math.min(totalPages, current + 1))
            }
            disabled={loading || currentPage === totalPages}
          >
            Next
          </button>
        </div>
      </div>
    </div>
  );
}
