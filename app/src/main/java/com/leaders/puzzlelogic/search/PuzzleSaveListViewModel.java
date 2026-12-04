package com.leaders.puzzlelogic.search;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.leaders.app.entities.PuzzleSearchPreferences;
import com.leaders.puzzlelogic.entities.PuzzleSave;
import com.leaders.puzzlelogic.enums.PuzzleCategory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class PuzzleSaveListViewModel extends ViewModel {
    private PuzzleCategory category;
    private final Map<PuzzleCategory, PuzzleSearchPreferences> preferencesByCategory;
    private boolean preferencesInitialized;
    private final MutableLiveData<List<PuzzleSave>> sourceSaves;
    private final MutableLiveData<PuzzleSaveCriteria> criteria;
    private final MediatorLiveData<List<PuzzleSave>> displayedSaves;

    public PuzzleSaveListViewModel() {
        category = PuzzleCategory.Official;
        preferencesByCategory = new EnumMap<>(PuzzleCategory.class);
        preferencesInitialized = false;
        sourceSaves = new MutableLiveData<>(Collections.emptyList());
        criteria = new MutableLiveData<>(PuzzleSaveCriteria.DEFAULT);
        displayedSaves = new MediatorLiveData<>();

        displayedSaves.addSource(sourceSaves, saves -> refresh());
        displayedSaves.addSource(criteria, c -> refresh());
    }

    public void initPreferences(@NonNull Map<PuzzleCategory, PuzzleSearchPreferences> saved) {
        if (preferencesInitialized) {
            return;
        }
        preferencesInitialized = true;
        preferencesByCategory.putAll(saved);
    }

    // Complete, unfiltered list (used to build filter options)
    @NonNull
    public LiveData<List<PuzzleSave>> getSourceSaves() {
        return sourceSaves;
    }

    // Filtered and sorted list, to be passed to PuzzleSaveGroupView
    @NonNull
    public LiveData<List<PuzzleSave>> getDisplayedSaves() {
        return displayedSaves;
    }

    @NonNull
    public PuzzleSaveCriteria getCriteria() {
        return Objects.requireNonNull(criteria.getValue());
    }

    public void setSaves(@NonNull List<? extends PuzzleSave> saves) {
        sourceSaves.setValue(new ArrayList<>(saves));
    }

    public void setSearchKey(@NonNull String searchKey) {
        updateCriteria(getCriteria().withSearchKey(searchKey));
    }

    @NonNull
    public PuzzleSearchPreferences getPreferences(@NonNull PuzzleCategory category) {
        PuzzleSearchPreferences preferences = preferencesByCategory.get(category);
        return preferences != null ? preferences : PuzzleSearchPreferences.getDefault();
    }

    public void setCategory(@NonNull PuzzleCategory category) {
        this.category = category;
        PuzzleSearchPreferences p = getPreferences(category);
        updateCriteria(getCriteria().withSortMode(p.getSortMode()).withFilters(p.getFilters()));
    }

    public void setSortMode(@NonNull PuzzleSortMode sortMode) {
        preferencesByCategory.put(category, getPreferences(category).withSortMode(sortMode));
        updateCriteria(getCriteria().withSortMode(sortMode));
    }

    public void setFilters(@NonNull PuzzleSaveFilters filters) {
        preferencesByCategory.put(category, getPreferences(category).withFilters(filters));
        updateCriteria(getCriteria().withFilters(filters));
    }

    private void updateCriteria(@NonNull PuzzleSaveCriteria newCriteria) {
        if (!newCriteria.equals(criteria.getValue())) {
            criteria.setValue(newCriteria);
        }
    }

    private void refresh() {
        displayedSaves.setValue(PuzzleSaveSearchEngine.apply(
                Objects.requireNonNull(sourceSaves.getValue()),
                Objects.requireNonNull(criteria.getValue())));
    }
}