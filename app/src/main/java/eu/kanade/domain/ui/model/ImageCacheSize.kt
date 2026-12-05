package eu.kanade.domain.ui.model

import dev.icerock.moko.resources.StringResource
import tachiyomi.i18n.MR

enum class ImageCacheSize(val titleRes: StringResource) {
    SMALL(MR.strings.pref_image_cache_size_small),
    MEDIUM(MR.strings.pref_image_cache_size_medium),
    LARGE(MR.strings.pref_image_cache_size_large),
}
