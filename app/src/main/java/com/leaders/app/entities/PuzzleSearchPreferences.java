package com.leaders.app.entities;

import androidx.annotation.NonNull;

import com.leaders.puzzlelogic.enums.PuzzleDifficulty;
import com.leaders.puzzlelogic.search.PuzzleSaveFilters;
import com.leaders.puzzlelogic.search.PuzzleSortMode;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

public final class PuzzleSearchPreferences {
    private final PuzzleSortMode sortMode;
    private final PuzzleSaveFilters filters;

    public PuzzleSearchPreferences(@NonNull PuzzleSortMode sortMode, @NonNull PuzzleSaveFilters filters) {
        this.sortMode = sortMode;
        this.filters = filters;
    }

    @NonNull
    public static PuzzleSearchPreferences getDefault() {
        return new PuzzleSearchPreferences(PuzzleSortMode.DIFFICULTY_ASC, PuzzleSaveFilters.NONE);
    }

    @NonNull public PuzzleSortMode getSortMode() { return sortMode; }
    @NonNull public PuzzleSaveFilters getFilters() { return filters; }

    @NonNull public PuzzleSearchPreferences withSortMode(@NonNull PuzzleSortMode m) {
        return new PuzzleSearchPreferences(m, filters);
    }
    @NonNull public PuzzleSearchPreferences withFilters(@NonNull PuzzleSaveFilters f) {
        return new PuzzleSearchPreferences(sortMode, f);
    }

    @NonNull
    public JSONObject toJson() throws JSONException {
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("sort_mode", sortMode.name());

        JSONArray difficulties = new JSONArray();
        for (PuzzleDifficulty difficulty : filters.getDifficulties()) difficulties.put(difficulty.name());
        jsonObject.put("difficulties", difficulties);

        JSONArray authors = new JSONArray();
        for (String author : filters.getAuthors()) authors.put(author);
        jsonObject.put("authors", authors);

        if (filters.getSolved() != null) {
            jsonObject.put("solved", filters.getSolved());
        }
        return jsonObject;
    }

    @NonNull
    public static PuzzleSearchPreferences fromJson(@NonNull JSONObject jo) {
        PuzzleSortMode sort = getDefault().getSortMode();
        Object sortMode = jo.opt("sort_mode");
        if (sortMode instanceof String) {
            try {
                sort = PuzzleSortMode.valueOf((String) sortMode);
            } catch (IllegalArgumentException ignored) { }
        }

        Set<PuzzleDifficulty> difficulties = EnumSet.noneOf(PuzzleDifficulty.class);
        JSONArray jaDifficulties = jo.optJSONArray("difficulties");
        if (jaDifficulties != null) {
            for (int i = 0; i < jaDifficulties.length(); i++) {
                try {
                    difficulties.add(PuzzleDifficulty.valueOf(jaDifficulties.optString(i, "")));
                } catch (IllegalArgumentException ignored) { }
            }
        }

        Set<String> authors = new HashSet<>();
        JSONArray jaAuthors = jo.optJSONArray("authors");
        if (jaAuthors != null) {
            for (int i = 0; i < jaAuthors.length(); i++) {
                String a = jaAuthors.optString(i, "");
                if (!a.isEmpty()) {
                    authors.add(a);
                }
            }
        }

        Object solvedValue = jo.opt("solved");
        Boolean solved = solvedValue instanceof Boolean ? (Boolean) solvedValue : null;

        return new PuzzleSearchPreferences(sort, new PuzzleSaveFilters(difficulties, authors, solved));
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof PuzzleSearchPreferences)) {
            return false;
        }
        PuzzleSearchPreferences other = (PuzzleSearchPreferences) o;
        return sortMode == other.sortMode && filters.equals(other.filters);
    }

    @Override
    public int hashCode() {
        return Objects.hash(sortMode, filters);
    }
}