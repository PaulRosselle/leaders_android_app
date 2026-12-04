package com.leaders.app.entities;

import androidx.annotation.NonNull;

import com.leaders.app.enums.AnimationSpeed;
import com.leaders.app.enums.CharacterSkinType;
import com.leaders.app.enums.HighlightColor;
import com.leaders.gamelogic.entities.Character;
import com.leaders.gamelogic.enums.CharacterCard;
import com.leaders.gamelogic.enums.CharacterType;
import com.leaders.puzzlelogic.enums.PuzzleCategory;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.EnumMap;
import java.util.Map;

public final class Settings {
    @NonNull
    private String userName;
    @NonNull
    private AnimationSpeed animationSpeed;
    @NonNull
    private HighlightColor highlightColor;
    private boolean animatePlayableItems;
    private boolean duelScreenAutoRotation;
    private boolean showSniperWarning;
    @NonNull
    private CharacterSkins characterSkins;
    @NonNull
    private DuelSetup duelSetup;
    @NonNull
    private final Map<PuzzleCategory, PuzzleSearchPreferences> puzzleSearchPreferences;
    private boolean isFirstLaunch;

    public Settings(){
        userName = "";
        animationSpeed = AnimationSpeed.Normal;
        highlightColor = HighlightColor.Default;
        animatePlayableItems = true;
        duelScreenAutoRotation = true;
        showSniperWarning = true;
        isFirstLaunch = true;
        characterSkins = new CharacterSkins();
        duelSetup = new DuelSetup();
        puzzleSearchPreferences = new EnumMap<>(PuzzleCategory.class);
    }

    @NonNull
    public static Settings getFromJson(@NonNull JSONObject joSettings) {
        Settings settings = new Settings();

        settings.userName = readString(joSettings, "user_name", settings.userName);
        settings.animationSpeed = readEnum(joSettings, "animation_speed", AnimationSpeed.class, settings.animationSpeed);
        settings.highlightColor = readEnum(joSettings, "highlight_color", HighlightColor.class, settings.highlightColor);
        settings.animatePlayableItems = readBoolean(joSettings, "animate_playable_items", settings.animatePlayableItems);
        settings.duelScreenAutoRotation = readBoolean(joSettings, "duel_screen_auto_rotation", settings.duelScreenAutoRotation);
        settings.showSniperWarning = readBoolean(joSettings, "show_sniper_warning", settings.showSniperWarning);
        settings.isFirstLaunch = readBoolean(joSettings, "is_first_launch", settings.isFirstLaunch);

        Object skins = joSettings.opt("character_skins");
        if (skins instanceof JSONObject) {
            try {
                settings.characterSkins = CharacterSkins.fromJson((JSONObject) skins);
            } catch (Exception e) {
                // If the json is invalid, we use the skins default value
            }
        }

        Object duelSetup = joSettings.opt("duel_setup");
        if (duelSetup instanceof JSONObject) {
            try {
                settings.duelSetup = DuelSetup.fromJson((JSONObject) duelSetup);
            } catch (Exception e) {
                // If the json is invalid, we use the default duel setup
            }
        }

        Object search = joSettings.opt("puzzle_search");
        if (search instanceof JSONObject) {
            for (PuzzleCategory category : PuzzleCategory.values()) {
                JSONObject joCategory = ((JSONObject) search).optJSONObject(category.name());
                if (joCategory != null) {
                    try {
                        settings.puzzleSearchPreferences.put(category, PuzzleSearchPreferences.fromJson(joCategory));
                    } catch (Exception e) {
                        // If the json is invalid, we use the default preferences
                    }
                }
            }
        }

        return settings;
    }

    @NonNull
    private static String readString(@NonNull JSONObject jsonObject,
                                     @NonNull String key,
                                     @NonNull String defaultValue) {
        Object value = jsonObject.opt(key);
        return value instanceof String ? (String) value : defaultValue;
    }

    private static boolean readBoolean(@NonNull JSONObject jsonObject,
                                       @NonNull String key,
                                       boolean defaultValue) {
        Object value = jsonObject.opt(key);
        return value instanceof Boolean ? (Boolean) value : defaultValue;
    }

    @NonNull
    private static <E extends Enum<E>> E readEnum(@NonNull JSONObject jo,
                                                  @NonNull String key,
                                                  @NonNull Class<E> enumClass,
                                                  @NonNull E defaultValue) {
        Object value = jo.opt(key);
        if (!(value instanceof String)) {
            return defaultValue;
        }

        try {
            return Enum.valueOf(enumClass, (String) value);
        } catch (IllegalArgumentException e) {
            return defaultValue;
        }
    }

    @NonNull
    public JSONObject getAsJson() throws JSONException {
        JSONObject joSettings = new JSONObject();

        joSettings.put("user_name", getUserName());
        joSettings.put("animation_speed", getAnimationSpeed().name());
        joSettings.put("highlight_color", getHighlightColor().name());
        joSettings.put("animate_playable_items", animatePlayableItems());
        joSettings.put("duel_screen_auto_rotation", duelScreenAutoRotation());
        joSettings.put("show_sniper_warning", showSniperWarning());
        joSettings.put("is_first_launch", isFirstLaunch());
        joSettings.put("character_skins", characterSkins.toJson());
        joSettings.put("duel_setup", duelSetup.toJson());
        JSONObject joSearch = new JSONObject();
        for (Map.Entry<PuzzleCategory, PuzzleSearchPreferences> e : puzzleSearchPreferences.entrySet()) {
            joSearch.put(e.getKey().name(), e.getValue().toJson());
        }
        joSettings.put("puzzle_search", joSearch);

        return joSettings;
    }

    @NonNull
    public String getUserName() {
        return userName;
    }

    public void setUserName(@NonNull String userName) {
        this.userName = userName;
    }

    @NonNull
    public AnimationSpeed getAnimationSpeed() {
        return animationSpeed;
    }

    public void setAnimationSpeed(@NonNull AnimationSpeed animationSpeed) {
        this.animationSpeed = animationSpeed;
    }

    @NonNull
    public HighlightColor getHighlightColor() {
        return highlightColor;
    }

    public void setHighlightColor(@NonNull HighlightColor highlightColor) {
        this.highlightColor = highlightColor;
    }

    public boolean animatePlayableItems() {
        return animatePlayableItems;
    }

    public void setAnimatePlayableItems(boolean animatePlayableItems) {
        this.animatePlayableItems = animatePlayableItems;
    }

    public boolean duelScreenAutoRotation() {
        return duelScreenAutoRotation;
    }

    public boolean showSniperWarning() {
        return showSniperWarning;
    }

    public void setDuelScreenAutoRotation(boolean duelScreenAutoRotation) {
        this.duelScreenAutoRotation = duelScreenAutoRotation;
    }

    public void setShowSniperWarning(boolean showSniperWarning) {
        this.showSniperWarning = showSniperWarning;
    }

    public boolean isFirstLaunch() {
        return isFirstLaunch;
    }

    public void setIsFirstLaunch(boolean isFirstLaunch) {
        this.isFirstLaunch = isFirstLaunch;
    }

    @NonNull
    public CharacterSkins getCharacterSkins() {
        return characterSkins;
    }

    @NonNull
    public CharacterSkinType getCharacterSkin(@NonNull CharacterCard card) {
        return characterSkins.getCharacterSkin(card);
    }

    @NonNull
    public CharacterSkinType getCharacterSkin(@NonNull Character character) {
        return characterSkins.getCharacterSkin(character.getCharacterType());
    }

    @NonNull
    public CharacterSkinType getCharacterSkin(@NonNull CharacterType characterType) {
        return characterSkins.getCharacterSkin(characterType.getCharacterCard());
    }

    public void setCharacterSkin(@NonNull CharacterCard card, @NonNull CharacterSkinType skinType) {
        characterSkins.setCharacterSkin(card, skinType);
    }

    public void setDuelSetup(@NonNull DuelSetup duelSetup) {
        this.duelSetup = duelSetup;
    }

    @NonNull
    public DuelSetup getDuelSetup() {
        return duelSetup;
    }

    @NonNull
    public PuzzleSearchPreferences getPuzzleSearchPreferences(@NonNull PuzzleCategory category) {
        PuzzleSearchPreferences preferences = puzzleSearchPreferences.get(category);
        return preferences != null ? preferences : PuzzleSearchPreferences.getDefault();
    }

    public void setPuzzleSearchPreferences(@NonNull PuzzleCategory category,
                                           @NonNull PuzzleSearchPreferences preferences) {
        puzzleSearchPreferences.put(category, preferences);
    }
}
