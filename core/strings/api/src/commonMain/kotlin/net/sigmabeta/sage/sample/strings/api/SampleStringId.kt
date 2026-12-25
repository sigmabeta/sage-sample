package net.sigmabeta.sage.sample.strings.api

import net.sigmabeta.sage.ui.SageStringId

/**
 * Every string the sample renders.
 *
 * One vocabulary for features, the shared renderer suite and the app shell. Values live in
 * `:core:strings:real`; neither the features nor the renderers know about `R.string`, and the apps
 * are no longer string owners. The apps install the shared [net.sigmabeta.sage.ui.StringProvider]
 * into SAGE's `LocalSageStringProvider` through `ProvideSageRenderers`, and the composition roots
 * only load the chosen font.
 *
 * The constant names are stable: `:core:strings:real` maps every entry, and a feature emits one of
 * these ids rather than a literal.
 */
enum class SampleStringId : SageStringId {
    APP_NAME,

    // Navigation shell.
    NAV_HOME,
    NAV_BROWSE,
    NAV_SEARCH,
    NAV_LIST_ITEMS,
    NAV_LIST_ITEMS_WITH_IMAGES,
    NAV_GRID_OF_IMAGES,
    NAV_CONTENT_DETAIL,
    NAV_SETTINGS,
    NAV_COMPONENT_LIBRARY,
    NAV_OPEN_SETTINGS_DESCRIPTION,
    NAV_BACK_DESCRIPTION,

    // Home.
    HOME_TITLE,
    HOME_SECTION_BIG_IMAGE,
    HOME_SECTION_GRID_IMAGES,
    HOME_EMPTY,
    HOME_ALL_ERROR,

    // Browse.
    BROWSE_TITLE,
    BROWSE_OPEN_LIST_ITEMS,
    BROWSE_OPEN_LIST_ITEMS_WITH_IMAGES,
    BROWSE_OPEN_GRID_OF_IMAGES,
    BROWSE_OPEN_CONTENT_DETAIL,

    // Content detail.
    CONTENT_DETAIL_TITLE,
    CONTENT_DETAIL_SECTION_DETAILS,
    CONTENT_DETAIL_SECTION_RELATED,
    CONTENT_DETAIL_SECTION_ITEMS,
    CONTENT_DETAIL_ITEM_CLICKED,
    CONTENT_DETAIL_NOT_FOUND,

    // List Items, List Items with Images and Grid of Images.
    LIST_ITEMS_TITLE,
    LIST_ITEMS_ITEM_CLICKED,
    LIST_ITEMS_EMPTY,
    LIST_ITEMS_ERROR,
    LIST_ITEMS_WITH_IMAGES_TITLE,
    LIST_ITEMS_WITH_IMAGES_ITEM_CLICKED,
    LIST_ITEMS_WITH_IMAGES_EMPTY,
    LIST_ITEMS_WITH_IMAGES_ERROR,
    GRID_OF_IMAGES_TITLE,
    GRID_OF_IMAGES_EMPTY,
    GRID_OF_IMAGES_ERROR,

    // Login.
    LOGIN_TITLE,
    LOGIN_USERNAME_LABEL,
    LOGIN_PASSWORD_LABEL,
    LOGIN_SUBMIT,
    LOGIN_SUBMITTING,
    LOGIN_REJECTED,
    LOGIN_THROTTLED,
    LOGIN_UNREACHABLE,
    LOGIN_DEMO_ACCOUNT_HINT,

    // Search.
    SEARCH_TITLE,
    SEARCH_HINT,
    SEARCH_CLEAR_DESCRIPTION,
    SEARCH_BACK_DESCRIPTION,
    SEARCH_PROMPT,
    SEARCH_NO_RESULTS,
    SEARCH_SECTION_LIST,
    SEARCH_SECTION_GRID,

    // Settings: app-contributed rows and sections. SAGE owns the shared titles and labels.
    SETTINGS_LABEL_FONT,
    SETTINGS_FONT_STANDARD,
    SETTINGS_FONT_INTER,
    SETTINGS_SECTION_SIMULATION,
    SETTINGS_LABEL_SIMULATE_DELAY,
    SETTINGS_DELAY_NONE,
    SETTINGS_DELAY_ONE_SECOND,
    SETTINGS_DELAY_TWO_SECONDS,
    SETTINGS_DELAY_FIVE_SECONDS,
    SETTINGS_LABEL_ANIMATION_SCALE,
    SETTINGS_ANIMATION_SCALE_ONE_X,
    SETTINGS_ANIMATION_SCALE_TWO_X,
    SETTINGS_ANIMATION_SCALE_THREE_X,
    SETTINGS_ANIMATION_SCALE_FIVE_X,
    SETTINGS_LABEL_DEMO_OUTCOME,
    SETTINGS_DEMO_OUTCOME_CONTENT,
    SETTINGS_DEMO_OUTCOME_EMPTY,
    SETTINGS_DEMO_OUTCOME_ERROR,
    SETTINGS_LABEL_HOME_SHOWS_SAME_CONTENT,
    SETTINGS_CAPTION_HOME_SHOWS_SAME_CONTENT,
    SETTINGS_LABEL_RESET_DEMO_DATA,
    SETTINGS_CAPTION_RESET_DEMO_DATA,
    SETTINGS_RESET_DEMO_DATA_SUCCESS,
    SETTINGS_RESET_DEMO_DATA_FAILURE,
    SETTINGS_CAPTION_TELEMETRY,

    // Settings: Account section (sign-in).
    SETTINGS_ACCOUNT_SECTION,
    SETTINGS_ACCOUNT_SIGNED_IN_AS,
    SETTINGS_ACCOUNT_SIGN_OUT,

    // Favorites (User-scoped data on Content detail).
    CONTENT_DETAIL_FAVORITE_ADD,
    CONTENT_DETAIL_FAVORITE_REMOVE,
    CONTENT_DETAIL_FAVORITE_FAILED,
}
